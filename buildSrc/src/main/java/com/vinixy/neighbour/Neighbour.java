package com.vinixy.neighbour;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import org.gradle.api.Project;
import org.gradle.api.tasks.Sync;
import org.gradle.api.tasks.TaskProvider;

/**
 * Builds the mod for one version of the game from the files for a neighbouring version, except those the folder has its
 * own version of. "renames.txt" says what only had another name there, "left-out.txt" which files have no counterpart and
 * "borrowed.txt" which ones suit better from another folder, with lines like "old com/vinixy/vista/fabric/HandFrame.java".
 */
public final class Neighbour {
    private record Rename(Set<String> files, Pattern from, String to) {
    }

    private final Project project;
    private final Project parent;
    private final List<Rename> renames = new ArrayList<>();
    private final List<String> leftOut = new ArrayList<>();
    private final Map<String, List<String>> borrowed = new TreeMap<>();

    public Neighbour(Project project, String parent) {
        this.project = project;
        this.parent = project.project(parent);
        // Its tasks are needed here.
        project.evaluationDependsOn(parent);
        Set<String> files = Set.of();
        for (String line : lines("renames.txt")) {
            if (line.startsWith("[")) {
                // A line [One Two] before some renames says that they are only for these files, [*.json] for all of that kind.
                files = new HashSet<>(List.of(line.substring(1, line.length() - 1).split(" ")));
                files.remove("all");
            } else if (!line.isBlank() && !line.startsWith("#")) {
                // Nothing after the arrow takes the words away.
                int cut = line.indexOf(" =>");
                renames.add(new Rename(files, Pattern.compile(line.substring(0, cut)), line.substring(cut + 3).stripLeading()));
            }
        }
        lines("left-out.txt").stream().filter(line -> !line.isBlank()).forEach(leftOut::add);
        lines("borrowed.txt").stream().filter(line -> !line.isBlank()).map(line -> line.split(" "))
                .forEach(part -> borrowed.computeIfAbsent(part[0], k -> new ArrayList<>()).add(part[1]));
    }

    /** All files the neighbour uses for this folder, for example "src/main/java", except those that are different here. */
    public TaskProvider<Sync> take(String folder) {
        String name = nameOf(folder);
        Path here = project.file(folder).toPath();
        return project.getTasks().register(name, Sync.class, task -> {
            List<String> others = borrowed.values().stream().flatMap(List::stream).toList();
            task.from(parent.file(folder), files -> files.exclude(others));
            if (parent.getTasks().getNames().contains(name)) {
                task.from(parent.getTasks().named(name), files -> files.exclude(others));
            }
            borrowed.forEach((from, names) -> task.from(project.getRootProject().file(from + "/" + folder),
                    files -> files.include(names)));
            task.exclude(file -> !file.isDirectory() && Files.exists(here.resolve(file.getPath())));
            task.exclude(leftOut);
            task.getInputs().property("renames", renames.toString());
            task.filesMatching(List.of("**/*.java", "**/*.json", "**/*.vsh", "**/*.fsh"), file -> {
                String of = file.getName().replace(".java", "");
                String kind = of.contains(".") ? "*" + of.substring(of.lastIndexOf('.')) : "*.java";
                List<Rename> ours = renames.stream().filter(r -> r.files.isEmpty() ? kind.equals("*.java")
                        : r.files.contains(of) || r.files.contains(kind)).toList();
                file.filter(line -> {
                    String text = line;
                    for (Rename rename : ours) {
                        text = rename.from.matcher(text).replaceAll(rename.to);
                    }
                    return text;
                });
            });
            task.into(project.getLayout().getBuildDirectory().dir("shared/" + folder));
        });
    }

    private static String nameOf(String folder) {
        StringBuilder name = new StringBuilder("shared");
        for (String part : folder.replace("src/", "").split("/")) {
            name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return name.toString();
    }

    private List<String> lines(String file) {
        Path path = project.file(file).toPath();
        try {
            return Files.exists(path) ? Files.readAllLines(path) : List.of();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
