<img src="docs/screenshots/home.jpg" width="100%" alt="Golden Palm home page with a bridal bouquet and a form for checking ballroom availability">

# Golden Palm Weddings

**A wedding booking system for a hotel, from picking a date to planning the day.** Couples choose a ballroom, a package and their vendors, and see the full price before they confirm. Staff run the bookings, the packages and the schedule for the day.

**[Run it yourself](#run-it)** · **[How double bookings are stopped](#the-interesting-parts)** · **[Who can do what](#who-can-do-what)**

`Java 17` `Spring Boot 3` `Spring Security` `Spring Data JPA` `MySQL` `H2` `Tailwind CSS` `JavaScript`

<br>

## A look inside

<img src="docs/screenshots/packages.jpg" width="100%" alt="Three wedding packages with prices, included services and optional add-ons">

<p align="center"><b>Wedding packages</b> · what is included, what is extra, and what it costs</p>

| | |
|:--:|:--:|
| <img src="docs/screenshots/vendors.jpg" alt="Vendor selection grouped into flowers, music and photography"><br>**Vendors** · optional extras, grouped by category | <img src="docs/screenshots/summary.jpg" alt="Booking summary with package, add-on, vendor and total price"><br>**Summary** · every cost listed before confirming |
| <img src="docs/screenshots/reservations.jpg" alt="Customer reservation with its wedding day itinerary open"><br>**My reservations** · edit, cancel, or open the day's itinerary | <img src="docs/screenshots/dashboard.jpg" alt="Staff dashboard with links to each management page"><br>**Staff dashboard** · one place for every task |
| <img src="docs/screenshots/manage-bookings.jpg" alt="Staff list of wedding bookings"><br>**Bookings** · who, when, where and how much | <img src="docs/screenshots/manage-packages.jpg" alt="Staff page for editing wedding packages"><br>**Packages** · prices, services and add-ons |

<sub>Golden Palm is a demo hotel. The screenshots use invented data.</sub>

<br>

## The interesting parts

**One ballroom, one wedding a day.** Checking a date and then saving the booking leaves a gap where two couples could both get in. The server locks the ballroom, checks the date, and only then saves. A test sends eight bookings for the same ballroom and date at the same moment, and exactly one succeeds.

**The server sets the price.** The browser shows a running total, but the server adds up the package, add-ons and vendors again from its own prices. If the two totals differ, the booking is refused and nothing is saved.

**Your booking is yours.** Customers can only open, change or cancel bookings they made. Staff can work with all of them. The check happens on the server, so changing the number in a web address gets you nowhere.

**One login page for everyone.** Customers and staff sign in at the same place, and each lands where they belong. Passwords are stored as BCrypt hashes.

<br>

## How it fits together

```mermaid
flowchart TB
    C[Customer pages] --> S
    A[Staff pages] --> S
    S[Spring Security<br>login and roles] --> R[REST controllers]
    R --> B[Services<br>booking and price rules]
    B --> J[Spring Data JPA]
    J --> D[(MySQL or H2)]
```

| Folder | What lives there |
|:--|:--|
| `src/main/java/.../config` | Login, roles and booking ownership |
| `src/main/java/.../controller` | The REST API |
| `src/main/java/.../service` | Booking, price and account rules |
| `src/main/java/.../model` | Database entities |
| `src/main/resources/static` | The web pages |
| `src/test` | Booking, price and permission tests |

<br>

## Run it

You need Java 17 or newer (last tested with Java 23). You don't need MySQL to try it.

```bash
git clone https://github.com/maliyah003/hotel-reservation-system-for-weddings.git
cd hotel-reservation-system-for-weddings
./gradlew bootRun --args='--spring.profiles.active=local'
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

Open <http://localhost:8080>. This mode keeps its data in a `data` folder inside the project.

The first start creates an IT officer account, `it.officer@hotel.com`, and prints its random password in the terminal once. To choose your own, put it in a file named `secrets.properties` next to `build.gradle`, which Git ignores:

```properties
admin.password=at-least-12-characters
```

Changing that line and restarting resets the password. You can also set it with the `ADMIN_PASSWORD` environment variable.

The site starts empty, so sign in as the IT officer and add a ballroom and a package. Then register as a customer and make a booking.

<details>
<summary><b>Run it with MySQL</b></summary>

<br>

1. Create an empty database called `wedding_db`. The tables are created for you.
2. Add your MySQL password to `secrets.properties`.

   ```properties
   spring.datasource.password=your-mysql-password
   ```

3. Start the site with `./gradlew bootRun`.

It connects to `localhost:3306` as `root`. To change that, add `spring.datasource.url` or `spring.datasource.username` to the same file.

If MySQL 8 answers "Public Key Retrieval is not allowed", add this line too:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/wedding_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
```

</details>

**Run the tests** with `./gradlew test`. They use a temporary in-memory database.

<br>

## Who can do what

| | Visitor | Customer | Receptionist | Coordinator | Hotel manager | IT officer |
|:--|:--:|:--:|:--:|:--:|:--:|:--:|
| Check dates | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Make a booking | | ✓ | | | | |
| Change or cancel a booking | | Own | ✓ | ✓ | ✓ | ✓ |
| Ballrooms, packages, vendors, itineraries | | | | ✓ | ✓ | ✓ |
| Customer accounts | | | | | ✓ | ✓ |
| Staff accounts | | | | | | ✓ |

<br>

## What's next

- Record which add-ons were chosen. They count towards the price, but staff can't see them on the booking yet.
- Online payments. The site doesn't take any at the moment.

<br>

---

Built by **[Malindu Gimhana](https://github.com/maliyah003)** · [Portfolio](https://www.malindugimhana.me) · [LinkedIn](https://www.linkedin.com/in/malindu-gimhana-700302224/)
