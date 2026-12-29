# Car Rental System

A Java console application for renting out cars. Data is stored in a local SQLite file, so it is still there the next time you start the program.

## Features

- Rent a car: shows the price and due date, and saves only after you confirm
- Return a car, with a late fee of 1.5 × the daily rate for each day after the due date
- Search available cars by brand or maximum daily price
- List, add and remove cars; a rented car cannot be removed
- Rental history that includes returned rentals and removed cars
- Recognises returning customers by phone number

## Setup

You need a JDK, version 17 or newer. Maven is not required: the included wrapper (`mvnw`) downloads it on first use.

```
git clone https://github.com/Surajp1602/CarRental.git
cd CarRental
```

On Windows, use `.\mvnw.cmd` instead of `./mvnw` below.

## Run

```
./mvnw package
java -jar target/car-rental.jar
```

The first run creates `car-rental.db` in the current folder with three example cars. To use another file, pass its path:

```
java -jar target/car-rental.jar my-cars.db
```

## Test

| Command | Runs |
|---|---|
| `./mvnw test` | Unit tests, using in-memory repositories |
| `./mvnw verify` | Unit tests, then integration tests against a temporary SQLite file |

GitHub Actions runs `verify` on every push and pull request.

## Sample session

The menu is shown once here to keep the sample short.

```
===== Car Rental System =====
1. Rent a car
2. Return a car
3. Search available cars
4. List all cars
5. Add a car
6. Remove a car
7. Rental history
8. Exit
Enter your choice: 1
Enter your name: Asha
Enter your phone number: 555-000-1111
Available cars:
C001 - Toyota Camry - $60.00 per day
C002 - Honda Accord - $70.00 per day
C003 - Mahindra Thar - $150.00 per day
Enter the car ID you want to rent: c002
Enter the number of days: 3
Car: Honda Accord
Rental days: 3
Due date: 2027-01-01
Total price: $210.00
Confirm rental (Y/N): Y
Car rented successfully to Asha (customer ID CUS1).

Enter your choice: 4
C001 - Toyota Camry - $60.00 per day
C002 - Honda Accord - $70.00 per day (rented)
C003 - Mahindra Thar - $150.00 per day

Enter your choice: 2
Enter the car ID you want to return: c002
Car returned successfully by Asha.

Enter your choice: 7
#1 C002 Honda Accord - Asha (CUS1) - 2026-12-29 to 2027-01-01 - $210.00 - returned 2026-12-29, late fee $0.00
```

## Design

| Package | Responsibility |
|---|---|
| `model` | Immutable records: `Car`, `Customer`, `Rental` |
| `repository` | Reading and writing data with JDBC |
| `service` | Business rules, with no console or SQL code |
| `ui` | The console menu |

```mermaid
classDiagram
    ConsoleUi --> CarService
    ConsoleUi --> RentalService
    CarService --> CarRepository
    CarService --> RentalRepository
    CarService --> TransactionRunner
    RentalService --> CarRepository
    RentalService --> CustomerRepository
    RentalService --> RentalRepository
    RentalService --> TransactionRunner
    CarRepository <|.. JdbcCarRepository
    CustomerRepository <|.. JdbcCustomerRepository
    RentalRepository <|.. JdbcRentalRepository
    TransactionRunner <|.. Database
    Rental --> Car
    Rental --> Customer

    class CarRepository {
        <<interface>>
    }
    class CustomerRepository {
        <<interface>>
    }
    class RentalRepository {
        <<interface>>
    }
    class TransactionRunner {
        <<interface>>
        +inTransaction(work)
    }
    class CarService {
        +addCar(id, brand, model, dailyPrice) Car
        +removeCar(carId) Car
        +allCars() List~Car~
        +availableCars() List~Car~
        +searchAvailableByBrand(brand) List~Car~
        +searchAvailableByMaxPrice(price) List~Car~
    }
    class RentalService {
        +quote(carId, days) Quote
        +rent(name, phone, carId, days) Rental
        +returnCar(carId) Rental
        +history() List~Rental~
    }
```

- Renting and returning each run in one transaction, so a failure part-way saves nothing.
- A unique index on unreturned rentals makes the database itself refuse a second active rental for the same car.
- Removing a car only hides it, so its rental history stays intact. Its ID cannot be used again.

## Limits

- Rentals last 1 to 365 days, and early returns are not refunded.
- There is no login: anyone using the program can manage cars and see the history.
