# Guess The Word — Java

This is the Java version of the existing Guess_The_Word project.


- GuessWord visual design
- dark/orange color palette
- login and registration flow
- player/admin roles
- 20 five-letter words
- random server-side word selection
- maximum 3 games per player per day
- maximum 5 guesses per game
- green/orange/grey Wordle evaluation
- repeated-letter handling
- previous-guess board
- win/loss messages
- admin daily report
- admin per-user report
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
