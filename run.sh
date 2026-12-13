#!/bin/sh
cd "$(dirname "$0")"
javac --release 17 -cp ".:mysql-connector-j-26.10.0.jar" *.java && java -cp ".:mysql-connector-j-26.10.0.jar" Main
