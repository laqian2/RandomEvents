# ctl.sh start|send "指令"...|stop|kill ；伺服器資料夾放在 $S。send 裡的「sleep 秒」會等
S=${S:?先設定 S=伺服器資料夾}; cd "$S" || exit 1
up() { pgrep -f 'nogui' >/dev/null; }
case $1 in
start) up && { echo "already running"; exit 1; }; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; pkill -f 'sleep infinity'; rm -f in world/session.lock; mkfifo in; : > run.log; (sleep infinity > in & echo $! > hold.pid; exec ${JAVA:-/usr/lib/jvm/java-25-openjdk-amd64/bin/java} -Xmx3G -jar ${JAR:-spigot-26.3.jar} nogui < in >> run.log 2>&1) &
 for i in $(seq 120); do sleep 1; grep -q 'Done (' run.log && break; done; grep -E 'Done \(|RandomEvents|ERROR|Exception' run.log | head -20;;
send) shift; up || { echo "not running"; exit 1; }; n=$(wc -l < run.log); for c in "$@"; do case "$c" in sleep*) $c;; *) timeout 5 bash -c 'echo "$0" > in' "$c"; sleep 0.4;; esac; done; sleep 0.6; tail -n +$((n+1)) run.log | cut -c1-900;;
stop) up || exit 0; timeout 5 bash -c 'echo stop > in'; for i in $(seq 40); do sleep 1; up || break; done; pkill -f 'sleep infinity'; tail -3 run.log;;
kill) pkill -9 -f nogui; pkill -f 'sleep infinity';;
esac
