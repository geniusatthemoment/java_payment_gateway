MAVEN_REPO := .m2
COMPOSE := docker-compose

.PHONY: up down logs ps test run build-image

up:
	$(COMPOSE) up -d --build

down:
	$(COMPOSE) down -v

logs:
	$(COMPOSE) logs -f --tail=200

ps:
	$(COMPOSE) ps

test:
	mvn -Dmaven.repo.local=$(MAVEN_REPO) test

run:
	mvn -Dmaven.repo.local=$(MAVEN_REPO) spring-boot:run

build-image:
	docker build -t payment-gateway-simulator:local .
