#!/system/bin/sh
# Acceptance helper: set mock scenario in the replica's app_settings prefs.
# Usage: sh /data/local/tmp/_set_mock.sh <normal|empty|error|slow>
SC="$1"
P=/data/data/com.example.novelreplica/shared_prefs/app_settings.xml
echo "DEBUG arg=$SC"
echo "DEBUG exists=$(ls -l $P 2>&1)"
/system/xbin/busybox sed -i 's#<string name="key_mock_scenario">[^<]*</string>##g' "$P"
echo "DEBUG step1=$?"
/system/xbin/busybox sed -i "s#</map>#<string name=\"key_mock_scenario\">$SC</string>\n</map>#" "$P"
echo "DEBUG step2=$?"
cat "$P"
echo "DEBUG end"
