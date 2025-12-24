SERVER = mike@shafe.com:/home/mike/DEV/
EXCLUDES = --exclude='.git' --exclude='target' --exclude='*.log'

build:
	mvn clean package

deploy: build
	scp -P 6942 target/moneyball-server-1.0-SNAPSHOT.jar $(SERVER)

.PHONY: build deploy
