IN="rtmp://localhost:1935/$MTX_PATH"
# recorta para 9:16 (não altera fonte já vertical)
V="crop='min(iw,ih*9/16)':ih,scale=720:1280"
send() { while true; do ffmpeg -loglevel error -i "$IN" "$@"; sleep 5; done; }
[ -n "$YT_URL" ] && send -c copy -f flv "$YT_URL" &
for U in "$IG_URL" "$TT_URL"; do
  [ -n "$U" ] && send -vf "$V" -c:v libx264 -preset veryfast -b:v 3000k -maxrate 3000k -bufsize 6000k -g 60 -c:a aac -b:a 128k -f flv "$U" &
done
trap 'kill 0' INT TERM
wait
