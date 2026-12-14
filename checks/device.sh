#!/usr/bin/env bash
set -eu
adb push build/dex/classes.dex /data/local/tmp/business-check.dex
adb shell chmod 444 /data/local/tmp/business-check.dex
adb shell 'CLASSPATH=/data/local/tmp/business-check.dex app_process /system/bin com.awasigogera.business.DocumentCheck /data/local/tmp/business-check.pdf'
adb pull /data/local/tmp/business-check.pdf build/result.pdf
python3 - <<'PY'
import re
pdf=open("build/result.pdf","rb").read()
assert pdf.startswith(b"%PDF") and pdf.rstrip().endswith(b"%%EOF")
assert len(re.findall(rb"/Type\s*/Page\b",pdf))==1
print("Android PDF contains one complete page")
PY
adb shell 'CLASSPATH=/data/local/tmp/business-check.dex app_process /system/bin com.awasigogera.business.ConnectivityCheck'
