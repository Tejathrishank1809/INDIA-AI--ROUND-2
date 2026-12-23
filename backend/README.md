# Twiggy Genie — AI-Powered Food Ordering Assistant

Twiggy Genie is an AI-powered food ordering assistant that helps customers discover restaurants, explore menus, manage shopping carts and place food orders through natural-language conversations.

The application combines Google's Gemini AI, MCP tool integration, Spring Boot, PostgreSQL and React to provide an intelligent food-ordering experience.

## 1. Features

- Gemini-powered conversational AI.
- Restaurant discovery by city and cuisine.
- Restaurant menu exploration.
- Natural-language dish selection.
- Shopping cart management.
- Order preview before confirmation.
- Secure order placement with explicit confirmation.
- Order tracking and cancellation.
- JWT-based customer authentication.
- MCP-based backend tool integration.
- PostgreSQL database persistence.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Frontend | React, Vite, JavaScript |
| Backend | Java, Spring Boot 3.3.5 |
| AI Model | Google Gemini |
| AI Integration | Google GenAI Java SDK |
| Agent Tools | MCP |
| Database | PostgreSQL |
| Authentication | Spring Security, JWT |
| Password Security | BCrypt |
| Backend Build | Maven |
| Frontend Build | npm, Vite |

## 3. System Architecture

```text
                 Customer
                    |
                    v
              React Frontend
                    |
                HTTP + JWT
                    |
                    v
            Spring Boot Backend
                    |
              Agent Controller
                    |
                    v
           Gemini Agent Service
                    |
                    v
               Google Gemini
                    |
              Function Calling
                    |
                    v
                MCP Tools
                    |
                    v
             MCP Tool Service
                    |
                    v
             Business Services
                /       \
              Cart     Orders
                \       /
                 JPA Layer
                    |
                    v
                PostgreSQL
```

## 4. Project Structure

### Backend

```text
twiggy-genie-backend/
├── src/
│   └── main/
│       ├── java/com/twiggy/genie/
│       │   ├── agent/
│       │   ├── auth/
│       │   ├── cart/
│       │   ├── config/
│       │   ├── mcp/
│       │   ├── menu/
│       │   ├── order/
│       │   ├── restaurant/
│       │   ├── security/
│       │   └── user/
│       └── resources/
├── pom.xml
├── README.md
└── ARCHITECTURE.md
```

### Frontend

```text
twiggy-genie-frontend/
├── src/
│   ├── App.jsx
│   ├── App.css
│   └── main.jsx
├── public/
├── package.json
└── vite.config.js
```

## 5. Prerequisites

Install the following:

- Java 21 or later.
- Apache Maven.
- Node.js and npm.
- PostgreSQL.
- Google Gemini API key.

## 6. Database Setup

1. Start PostgreSQL.
2. Create a database named `twiggy_genie`.
3. Configure the database connection in the backend's `application.properties`.
4. Configure your database credentials privately.

The default local database URL used during development is:

`jdbc:postgresql://localhost:5433/twiggy_genie`

Never commit database passwords to GitHub.

## 7. Backend Setup

Open the backend project in Spring Tool Suite:

1. Select File → Import.
2. Select Existing Maven Projects.
3. Browse to the backend project directory.
4. Finish the import.
5. Run `TwiggyGenieApplication.java` as a Spring Boot application.

Configure the Gemini environment variable:

`GOOGLE_API_KEY`

Configure the JWT signing secret:

`APP_JWT_SECRET`

The Gemini model can be configured using:

`GEMINI_MODEL`

The configured default model is `gemini-3.5-flash-lite`.

Alternatively, run the backend using Command Prompt:

```cmd
mvn clean test
mvn spring-boot:run
```

Backend URL:

`http://localhost:8080`

Health check:

`http://localhost:8080/actuator/health`

## 8. Frontend Setup

Open another Command Prompt window and navigate to the frontend directory.

Install dependencies:

```cmd
npm install
```

Start the development server:

```cmd
npm run dev
```

Open the Vite development URL:

`http://localhost:5173`

Create a production build:

```cmd
npm run build
```

## 9. AI Agent and MCP Integration

The AI agent uses Google's Gemini model with function calling to understand customer messages and select relevant backend tools.

Agent API:

`POST /api/agent/chat`

The conversational agent supports the following tools:

- `search_restaurants`
- `get_menu`
- `add_to_cart`
- `view_cart`
- `preview_order`
- `track_order`

The backend also exposes an MCP HTTP endpoint:

`POST /mcp`

The MCP controller provides eight commerce tools, including restaurant search, menu retrieval, cart operations, order preview, placement, tracking and cancellation.

Gemini receives tool definitions, selects an appropriate tool when needed, and uses the tool result to generate a natural-language response.

## 10. Order Workflow

1. Customer searches for restaurants.
2. Customer selects a restaurant.
3. Customer explores the menu.
4. Customer adds dishes to the shopping cart.
5. Customer requests an order preview.
6. Application displays the order details and total.
7. Customer explicitly confirms order placement.
8. Customer can track or cancel an eligible order.

An order preview does not mean that an order has been placed.

The conversational AI does not directly place or cancel orders. These actions require the application's explicit order controls.

## 11. Authentication and Security

- Customer authentication uses JWT.
- Passwords are protected using BCrypt hashing.
- Protected endpoints validate JWT tokens.
- Cart and order operations are scoped to the authenticated customer.
- Order placement requires explicit confirmation.
- Database credentials, Gemini API keys and JWT secrets must remain private.
- Sensitive configuration must not be committed to source control.

## 12. Verification and Testing

The following application workflows were manually verified:

- Customer login.
- Gemini conversational interaction.
- Restaurant search.
- Restaurant menu retrieval.
- Natural-language dish selection.
- Adding dishes to the cart.
- Viewing the shopping cart.
- Order preview.
- Explicit order placement.
- Order cancellation.
- Duplicate cancellation protection.

Backend build:

`mvn clean test` — BUILD SUCCESS.

Note: Maven currently reports no automated test sources. The application workflows listed above were manually verified.

Frontend build:

`npm run build` — successful production build.

## 13. Future Enhancements

- Automated unit and integration testing.
- Advanced AI restaurant recommendations.
- More comprehensive agent evaluation.
- Production deployment and monitoring.
- Expanded MCP client compatibility testing.

---

**Twiggy Genie — Your Intelligent Food Ordering Companion.**