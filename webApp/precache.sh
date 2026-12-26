#!/usr/bin/env bash
# يكتب في sw.js قائمة ملفات التوزيعة واسم ذاكرة خاصاً بالنسخة، فيحفظها العامل كلها عند تثبيته
# (العمل بلا إنترنت من أول زيارة)، وتُحذف ذاكرة النسخ السابقة.
# الاستخدام: webApp/precache.sh <مجلد التوزيعة> <معرّف النسخة>
set -euo pipefail
dist="$1"; version="$2"
cd "$dist"
list=$(find . -type f -not -path './.*' ! -name '*.map' ! -path './admin/*' ! -name 'sw.js' ! -name 'BUILD.txt' ! -name '*.LICENSE.txt' | sed 's|^\./||' | sort | awk '{printf "%s\"./%s\"", (NR>1?",":""), $0}')
sed -i "s|const CACHE = '[^']*';|const CACHE = 'mahyay-${version}';|; s|const PRECACHE = \[[^]]*\];|const PRECACHE = ['./',${list}];|" sw.js
grep -q "mahyay-${version}" sw.js
