# Guess The Word — Java

This is the Java version of the existing Guess_The_Word project.

## What is preserved

- Same GuessWord visual design
- Same dark/orange color palette
- Same login and registration flow
- Same player/admin roles
- Same 20 five-letter words
- Same random server-side word selection
- Same maximum 3 games per player per day
- Same maximum 5 guesses per game
- Same green/orange/grey Wordle evaluation
- Same repeated-letter handling
- Same previous-guess board
- Same win/loss messages
- Same admin daily report
- Same admin per-user report
- Target word is never sent to the browser

## Technology

- Java 17
- Spring Boot
- Spring JDBC
- SQLite
- Plain HTML/CSS/JavaScript frontend using the original UI structure

## Run

Install Java 17+ and Maven.

```bash
mvn spring-boot:run
```

Then open:

http://localhost:5000/login.html

## Default admin

Username:

```text
admin
```

Password:

```text
Admin@123
```

The SQLite database is created automatically as `guessword.db`.

## Build

```bash
mvn clean package
java -jar target/guess-the-word-1.0.0.jar
```
