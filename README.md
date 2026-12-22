# URL Shortener API

[![ci](https://github.com/Ayush0612005/url-shortener-springboot/actions/workflows/ci.yml/badge.svg)](https://github.com/Ayush0612005/url-shortener-springboot/actions/workflows/ci.yml)

A REST API that turns long URLs into short links. Users register, create links with an optional expiry date, manage
their own links and see how often each one is used. Built with Spring Boot, MySQL and Redis.

![Architecture of the URL shortener](screenshots/urlshortenerapi.drawio.png)

## What it does

- **Short links:** each link gets a unique Base62 code, and `GET /{shortCode}` redirects to the original URL.
- **Expiry:** a link can have an expiry date, which its owner can change later.
- **Analytics:** click count, last access time and status (active or expired) for each link.
- **Accounts:** registration and login with JWT. Users can only see and change their own links.

## Design notes

- **Codes cannot collide.** The code is the row's database id in Base62, so no random generation or retry is needed.
- **Redirects are cached in Redis** for 24 hours, so a cached link skips the lookup in MySQL.
- **Clicks are counted with one atomic update** on every redirect, cached or not. The same update checks expiry, so an
  expired or deleted link stops working at once and parallel clicks are not lost.
- **Ownership is checked in the service layer,** so one user cannot delete, extend or inspect another user's link.
- **Errors have one format.** A global exception handler covers validation, authentication and missing links.

## Stack

| Part | Built with |
| --- | --- |
| Language and framework | Java 21, Spring Boot 3.5 |
| Security | Spring Security, JWT (JJWT), BCrypt |
| Data | MySQL, Spring Data JPA, Hibernate |
| Cache | Redis |
| API docs | springdoc-openapi (Swagger UI) |
| Tests | JUnit 5, Mockito |

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Create an account |
| `POST` | `/api/auth/login` | Log in and get a JWT |
| `POST` | `/api/urls` | Create a short link |
| `GET` | `/api/urls/my-urls` | List your links |
| `PUT` | `/api/urls/{id}/expiration` | Change the expiry date |
| `DELETE` | `/api/urls/{id}` | Delete a link |
| `GET` | `/api/urls/{id}/analytics` | Clicks, last access and status |
| `GET` | `/{shortCode}` | Redirect to the original URL |

Everything under `/api/urls` needs the header `Authorization: Bearer <token>`.

<details>
<summary><b>Screenshots</b></summary>
<br>

| Swagger UI | Stored links in MySQL |
| --- | --- |
| ![Swagger UI](screenshots/swagger-home.png) | ![Rows of the URL table](screenshots/mysql-urls.png) |
| **Register** | **Login** |
| ![Register request](screenshots/register-api.png) | ![Login request](screenshots/login-api.png) |

</details>

## Run it locally

You need JDK 21, MySQL, and Redis on `localhost:6379`.

```bash
git clone https://github.com/Ayush0612005/url-shortener-springboot.git
cd url-shortener-springboot
mysql -u root -p -e "CREATE DATABASE url_shortener"
```

Set these environment variables:

| Variable | Value |
| --- | --- |
| `DB_USERNAME`, `DB_PASSWORD` | your MySQL login (the user defaults to `root`) |
| `JWT_SECRET` | a Base64-encoded key of at least 32 bytes, for example from `openssl rand -base64 48` |

```bash
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

Swagger UI is then at <http://localhost:8080/swagger-ui/index.html>.

## Tests

```bash
./mvnw test
```

Unit tests cover registration, login and link ownership. Integration tests open links as an anonymous visitor and check
click counts, expiry and deletion on real MySQL and Redis, so both must be running. CI runs them on every push.

## License

[MIT](LICENSE)
