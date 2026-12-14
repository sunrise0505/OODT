#!/bin/zsh
set -e
cd -- "${0:A:h}"

# 仅为本次启动切换 JDK，保留终端中其他项目的 Java 版本。
if ! game_jdk=$(/usr/libexec/java_home -F -v 25 2>/dev/null); then
    print -u2 "未找到 JDK 25。请安装 JDK 25 后再启动《保卫水果》。"
    exit 1
fi
export JAVA_HOME="$game_jdk"
export PATH="$JAVA_HOME/bin:$PATH:/opt/homebrew/bin:/usr/local/bin"
if ! command -v mvn >/dev/null; then
    print -u2 "未找到 Maven。请安装 Maven 3.9 或更高版本后再启动。"
    exit 1
fi
exec mvn javafx:run
