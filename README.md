# MIRAGE - Restaurant Management System

A desktop restaurant system in Java Swing with a SQLite database. It runs the till and the menu behind it: staff sign in with a role, the menu is maintained in the app, orders are taken and paid for at the counter, and every order keeps its receipt and its place in the history.

![The new order screen](screenshots/02-new-order.png)

## What it does

- **Staff accounts.** Sign in with a username and password. Two roles, ADMIN and CASHIER. On the very first launch the app asks for the first administrator instead of shipping a default account.
- **Menu maintenance.** Categories, items, prices, descriptions and availability, with a section per item so the till can separate food, hot drinks and cold drinks.
- **Point of sale.** Pick items, change quantities, choose dine-in, takeaway or delivery, assign a table, and send the order through.
- **Payments and receipts.** Record the payment, print the receipt, or save a copy as a text file for the customer.
- **Order history.** Search past orders, reopen one, check its status and reprint its receipt.
- **Dashboard.** The day's figures at the top of the app: open orders, sales and tax.

## Screens

| Sign in | Menu |
| --- | --- |
| ![Sign in](screenshots/01-sign-in.png) | ![Menu](screenshots/03-menu.png) |

![Receipt](screenshots/04-receipt.png)

## How it is built

- Java 17 and Swing, no UI framework: the look (colours, fonts, buttons, cards, tables) is a small kit of my own in `UiKit`, about 1,900 lines.
- SQLite through JDBC. The schema lives in `src/main/resources/schema.sql` and is created on first run, so the app needs no database server.
- Eight classes, about 5,300 lines:

| Class | What it is responsible for |
| --- | --- |
| `RestaurantApp` | starts the app, checks the database is reachable, opens the sign-in |
| `LoginDialog` | sign-in, and creating the first administrator |
| `PasswordHasher` | salted PBKDF2-HMAC-SHA256 password hashing |
| `Database` | connection handling, schema creation, small migrations |
| `RestaurantRepository` | every SQL statement, in one place |
| `RestaurantFrame` | the main window, navigation, dashboard, menu and orders pages |
| `PosPage` | the till: menu grid, cart, totals, payment, receipt |
| `UiKit` | the visual kit used by every screen |

- Passwords are never stored in plain text: each one gets its own 16-byte salt and 310,000 PBKDF2-HMAC-SHA256 iterations, and verification compares in constant time.
- The database file is `restaurant_management.db` next to the app. `RMS_DB_URL` moves it, `RMS_TAX_RATE` sets the tax rate (default 0).

## How to run it

Needs JDK 17 or newer. Maven is optional.

```
mvn package
java -jar target/RestaurantManagementSystem.jar
```

Without Maven, `BUILD-AND-RUN.md` has the plain `javac` and `java` commands with the SQLite JDBC driver on the classpath.

The first launch asks you to create the administrator account (a password of at least 10 characters). Everything else is added from inside the app.

## Documentation

`docs/MIRAGE_Project_Documentation_EN.pdf` is the project report: requirements, design, the database, the implementation, testing, and what is left to do.

## Notes

This started as a university team project for a software engineering course. The report in `docs/` was written for the submission.
