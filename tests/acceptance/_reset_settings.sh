#!/system/bin/sh
# Acceptance helper: reset replica app_settings to defaults (normal mock, LIGHT skin,
# font level 2 = 1.00x) after mock-scenario testing.
P=/data/data/com.example.novelreplica/shared_prefs/app_settings.xml
/system/xbin/busybox sed -i 's#<string name="key_mock_scenario">[^<]*</string>##g' "$P"
/system/xbin/busybox sed -i 's#<string name="key_skin_mode">[^<]*</string>#<string name="key_skin_mode">LIGHT</string>#' "$P"
/system/xbin/busybox sed -i 's#<int name="key_font_scale_level" value="[0-9]*" />#<int name="key_font_scale_level" value="2" />#' "$P"
/system/xbin/busybox sed -i 's#</map>#<string name="key_mock_scenario">normal</string>\n</map>#' "$P"
cat "$P"
