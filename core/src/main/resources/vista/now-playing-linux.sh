#!/bin/sh
# Vista Client: prints what is playing, once a second, for the music element of the HUD.
# It asks the desktop's own media players through playerctl and sends nothing anywhere.
command -v playerctl >/dev/null || exit 1
tab=$(printf '\t')
format="{{playerName}}$tab{{status}}$tab{{position}}$tab{{mpris:length}}$tab{{title}}$tab{{artist}}$tab{{xesam:url}}"
last=
while :; do
    playerctl --all-players metadata --format "$format" 2>/dev/null | head -n 8 | while IFS= read -r line; do
        printf '%s\t\t\n' "$line"
    done
    # The picture goes on its own line for the player in front, and only when it is a file on this computer.
    art=$(playerctl metadata mpris:artUrl 2>/dev/null)
    case $art in
        file://*)
            if [ "$art" != "$last" ]; then
                last=$art
                line=$(playerctl metadata --format "$format" 2>/dev/null)
                path=${art#file://}
                # Spaces are the only signs that file addresses commonly change.
                [ -f "$path" ] || path=$(printf '%s' "$path" | sed 's/%20/ /g')
                if [ -f "$path" ] && [ "$(wc -c < "$path")" -lt 1000000 ]; then
                    printf '%s\t\t%s\n' "$line" "$(base64 < "$path" | tr -d '\n')"
                fi
            fi ;;
    esac
    echo . || exit
    sleep 1
done
