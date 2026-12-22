#!/bin/sh
# ./run.sh = start the program, ./run.sh test = run the tests
cd "$(dirname "$0")" || exit 1
javac -encoding UTF-8 -d out src/algosystem/*/*.java || exit 1
if [ "$1" = "test" ]; then
    exec java -cp out algosystem.test.SelfTest
fi
exec java -cp out algosystem.app.Main
