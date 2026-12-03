#!/usr/bin/env bash
# Xuất report.html thành PDF bằng WeasyPrint.
# Ưu tiên venv cục bộ .venv, sau đó lệnh weasyprint trong PATH.
set -euo pipefail
cd "$(dirname "$0")"

if [ -x ".venv/bin/weasyprint" ]; then
  WEASYPRINT=".venv/bin/weasyprint"
elif command -v weasyprint >/dev/null 2>&1; then
  WEASYPRINT="weasyprint"
else
  echo "Chưa có WeasyPrint. Cài bằng:"
  echo "  python3 -m venv .venv && .venv/bin/pip install weasyprint"
  exit 1
fi

"$WEASYPRINT" report.html BaoCao_OurCraft_OOP.pdf
echo "Đã xuất: $(pwd)/BaoCao_OurCraft_OOP.pdf"
