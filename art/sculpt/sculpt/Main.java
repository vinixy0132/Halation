package sculpt;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Makes the models: Main FOLDER [names or beginnings of names]. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        List<Model> all = new ArrayList<>();
        Hats.all(all);
        Ears.all(all);
        Plumes.all(all);
        Bones.all(all);
        Furs.all(all);
        Pals.all(all);
        Set<String> only = Set.of(args).size() > 1 ? Set.of(args) : null;
        for (Model m : all) {
            if (only == null || only.stream().anyMatch(m.name::startsWith)) {
                System.out.println(Baker.bake(m, Path.of(args[0])));
            }
        }
    }
}
