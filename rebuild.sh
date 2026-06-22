#!/bin/zsh
set -e

cd "$(dirname "$0")"

JDBC_JAR="lib/mysql-connector-j-9.7.0.jar"

if [[ ! -f "$JDBC_JAR" ]]; then
  echo "缺少 MySQL JDBC 驱动: $JDBC_JAR"
  exit 1
fi

rm -rf bin
mkdir -p bin
javac -encoding UTF-8 -d bin -cp "$JDBC_JAR" $(find src -name "*.java")
cp -R assets bin/assets

echo "重新编译完成。"
echo "请在 Eclipse 中右键项目，选择 Refresh，然后运行 Main.java。"
