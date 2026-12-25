#!/bin/sh
# Vista Client: prints what Spotify or Apple Music is playing, every two seconds, for the music element of the HUD.
# macOS asks once whether Minecraft may talk to these programs. Nothing is sent anywhere.
ask() {
    osascript 2>/dev/null <<END
tell application "$1"
    if player state is stopped then return ""
    set t to character id 9
    set s to "0"
    if player state is playing then set s to "1"
    return "$1 $3" & t & s & t & (round (player position * 1000)) & t & (round ((duration of current track) * $2)) & t & (name of current track) & t & (artist of current track) & t
end tell
END
}
while :; do
    pgrep -x Spotify >/dev/null && ask Spotify 1
    pgrep -x Music >/dev/null && ask Music 1000 "(Apple Music)"
    echo . || exit
    sleep 2
done
