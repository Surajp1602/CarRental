# Car Rental System

Car rental software in Java, with a website, a REST API and a console menu that share the same rules and the same SQLite database.

The website uses a made-up brand, **Overhill**. It is a portfolio concept: there is no such company, and no real cars are for rent.

![The landing page: hills at sunrise and a car on the road](docs/home.jpg)

| | |
|---|---|
| ![The road passes every free car](docs/road.jpg) | ![Booking a car, with the full price](docs/booking.jpg) |
| ![The admin page](docs/admin.jpg) | <img src="docs/phone.jpg" width="240" alt="The landing page on a phone"> |

## Features

- Search cars that are free for your dates, by brand or maximum daily price
- Book for today or up to a year ahead, with the full price shown before you confirm
- Return a car, with a late fee of 1.5 × the daily rate for each day after the due date
- Cancel a booking up to the day before pick-up
- Admin login to add and remove cars and to read the rental history

## Run the website

You need a JDK (17 or newer) and Node.js (22.12 or newer). Maven is not required: the included wrapper downloads it on first use. The website runs as two programs, so use two terminals.

**1. The backend**, from the project folder. Choose your own admin password; the backend does not start without one.

Windows PowerShell:

```
.\mvnw.cmd package
$env:ADMIN_PASSWORD = "choose-a-password"
java -jar target/car-rental.jar web
```

macOS or Linux:

```
./mvnw package
ADMIN_PASSWORD="choose-a-password" java -jar target/car-rental.jar web
```

**2. The frontend**, from the `frontend` folder:

```
npm install
npm run dev
```

Open http://localhost:5173. The admin page is at http://localhost:5173/admin, and the username is `admin`.

The first run creates `car-rental.db` in the current folder with three example cars. To use another file or port, add `--carrental.database=my-cars.db` or `--server.port=9090` to the `java` command. If you change the port, set `API_URL` (for example `http://127.0.0.1:9090`) before you start the frontend.

## Run the console version

```
java -jar target/car-rental.jar
```

It uses the same `car-rental.db`. To use another file, pass its path: `java -jar target/car-rental.jar my-cars.db`. The console is meant for staff, so it has no login.

## Test

| Command | Folder | Runs |
|---|---|---|
| `./mvnw test` | project | Unit tests, using in-memory repositories |
| `./mvnw verify` | project | Unit tests, then integration tests of the database and the API |
| `npm run e2e` | `frontend` | A real browser against the real backend: booking, returning, cancelling, admin, keyboard use, accessibility and a stopped backend |
| `npm run jury` | `frontend` | Speed, layout and accessibility checks of the landing page. The backend must be running |

Before `npm run e2e`, run `./mvnw package` in the project folder and `npm run build` in `frontend`. The test uses its own temporary database.

GitHub Actions runs `./mvnw verify` on every push and pull request. The frontend tests run only on your own computer.

## API

| Request | Does |
|---|---|
| `GET /api/cars?brand=&maxPrice=&startDate=&days=` | Lists cars that are free for the whole period |
| `GET /api/cars/{id}/quote?startDate=&days=` | Gives the price |
| `POST /api/rentals` | Books a car |
| `POST /api/returns` | Returns a car, using its ID and the customer's phone number |
| `POST /api/cancellations` | Cancels a booking that has not started |
| `POST /api/admin/login`, `POST /api/admin/logout`, `GET /api/admin/session` | Admin session |
| `GET`, `POST /api/admin/cars`, `DELETE /api/admin/cars/{id}` | Lists, adds and removes cars |
| `GET /api/admin/rentals` | Rental history |

Errors come back as JSON with a readable `detail`: 400 for invalid input, 401 when not logged in, 403 for a missing security token, 404 when nothing matches and 409 when the car is taken.

## Design

```mermaid
flowchart LR
    Browser[React website] -->|/api| Api[api: controllers]
    Console[ui: console menu] --> Service
    Api --> Service[service: business rules]
    Service --> Repository[repository: interfaces and JDBC]
    Repository --> Database[(SQLite)]
```

| Part | Responsibility |
|---|---|
| `model` | Immutable records: `Car`, `Customer`, `Rental` |
| `repository` | Reading and writing data with JDBC |
| `service` | Business rules, with no web, console or SQL code |
| `api` | REST endpoints, admin login and error messages, with Spring Boot |
| `ui` | The console menu |
| `frontend` | The website, in React |

- Booking, returning and cancelling each run in one transaction, so a failure part-way saves nothing.
- Two rentals of one car can never overlap. The service checks first, and a database trigger refuses it even if two people book at the same moment.
- Removing a car only hides it, so its rental history stays intact. Its ID cannot be used again.
- No car, price or date is written into the website. It asks the API, and shows a message and a retry button if the backend is down.
- The browser only talks to the frontend server, which passes `/api` on to the backend. Both share one address, so the login cookie needs no cross-site rules.
- On the landing page, one sine formula in `frontend/src/lib/road.js` both draws the road and steers the car along it.

## Limits

- The backend accepts connections only from the same computer. To publish the site, you would need a web server that serves `frontend/dist` and passes `/api` on, over HTTPS.
- The admin login does not limit repeated password attempts.
- A car ID and phone number are enough to return a car or cancel a booking. There are no customer accounts.
- Early returns are not refunded.
- The database stores no body type, so the website draws known off-roaders one way and every other car as a saloon.
