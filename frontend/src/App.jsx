import { useEffect, useState } from "react";
import "./App.css";

// Railway production backend with localhost fallback for local development.
const API =
  import.meta.env.VITE_API_URL ||
  "http://localhost:8080";

function App() {
  const [token, setToken] = useState(
    localStorage.getItem("twiggy_token") || ""
  );

  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("twiggy_user") || "null");
    } catch {
      return null;
    }
  });

  const [mode, setMode] = useState("login");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  const [messages, setMessages] = useState([
    {
      role: "assistant",
      text: "Hi! I'm Twiggy Genie, your Gemini-powered food assistant. I can help you discover restaurants, explore menus, manage your cart and preview orders."
    }
  ]);

  const [authForm, setAuthForm] = useState({
    fullName: "",
    email: "",
    password: "",
    address: "",
    diet: "veg",
    allergens: "",
    city: "Bengaluru",
    defaultBudget: "1000"
  });

  const [command, setCommand] = useState("");
  const [restaurants, setRestaurants] = useState([]);
  const [menu, setMenu] = useState([]);
  const [selectedRestaurant, setSelectedRestaurant] = useState(null);
  const [cart, setCart] = useState(null);
  const [preview, setPreview] = useState(null);
  const [latestOrder, setLatestOrder] = useState(null);
  const [orderId, setOrderId] = useState("");

  useEffect(() => {
    if (token) {
      refreshCart().catch(() => {});
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function addMessage(role, text) {
    setMessages((current) => [...current, { role, text }]);
  }

  function getErrorText(data) {
    if (typeof data === "string") return data;

    return (
      data?.message ||
      data?.error ||
      data?.detail ||
      "The request could not be completed."
    );
  }

  async function authenticate(event) {
    event.preventDefault();
    setBusy(true);
    setMessage("");

    try {
      const endpoint =
        mode === "signup" ? "/api/auth/signup" : "/api/auth/login";

      const payload =
        mode === "signup"
          ? {
              fullName: authForm.fullName,
              email: authForm.email,
              password: authForm.password,
              address: authForm.address,
              diet: authForm.diet,
              allergens: authForm.allergens
                .split(",")
                .map((item) => item.trim())
                .filter(Boolean),
              city: authForm.city,
              defaultBudget: Number(authForm.defaultBudget)
            }
          : {
              email: authForm.email,
              password: authForm.password
            };

      const response = await fetch(`${API}${endpoint}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(getErrorText(data));
      }

      if (!data.token) {
        throw new Error("The server did not return an authentication token.");
      }

      setToken(data.token);
      setUser(data.user || null);

      localStorage.setItem("twiggy_token", data.token);
      localStorage.setItem(
        "twiggy_user",
        JSON.stringify(data.user || null)
      );

      setMessage("Successfully signed in.");

      setMessages([
        {
          role: "assistant",
          text: `Welcome${data.user?.fullName ? `, ${data.user.fullName}` : ""}! I'm ready to help you find something delicious.`
        }
      ]);
    } catch (error) {
      setMessage(error.message);
    } finally {
      setBusy(false);
    }
  }

  function logout() {
    localStorage.removeItem("twiggy_token");
    localStorage.removeItem("twiggy_user");

    setToken("");
    setUser(null);
    setRestaurants([]);
    setMenu([]);
    setSelectedRestaurant(null);
    setCart(null);
    setPreview(null);
    setLatestOrder(null);
    setOrderId("");

    setMessages([
      {
        role: "assistant",
        text: "You have been logged out. Sign in again whenever you are ready."
      }
    ]);

    setMessage("");
  }

  async function callMcp(name, args = {}) {
    if (!token) {
      throw new Error("Please log in before using Twiggy Genie.");
    }

    const response = await fetch(`${API}/mcp`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
        Authorization: `Bearer ${token}`,
        "MCP-Protocol-Version": "2025-03-26"
      },
      body: JSON.stringify({
        jsonrpc: "2.0",
        id: Date.now(),
        method: "tools/call",
        params: {
          name,
          arguments: args
        }
      })
    });

    let rpc;

    try {
      rpc = await response.json();
    } catch {
      throw new Error("The MCP server returned an invalid response.");
    }

    if (!response.ok) {
      throw new Error(getErrorText(rpc));
    }

    if (rpc.error) {
      throw new Error(rpc.error.message || "MCP request failed.");
    }

    const result = rpc.result;

    if (result?.isError) {
      const errorText =
        result.content?.map((item) => item.text || "").join("\n") ||
        "The MCP tool returned an error.";

      throw new Error(errorText);
    }

    const textContent = result?.content
      ?.filter((item) => item.type === "text")
      .map((item) => item.text)
      .join("\n");

    if (!textContent) {
      return result;
    }

    try {
      return JSON.parse(textContent);
    } catch {
      return textContent;
    }
  }

  async function callAgent(userMessage, history) {
    if (!token) {
      throw new Error("Please log in before chatting with Twiggy Genie.");
    }

    const response = await fetch(`${API}/api/agent/chat`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`
      },
      body: JSON.stringify({
        message: userMessage,
        history
      })
    });

    let data;

    try {
      data = await response.json();
    } catch {
      throw new Error("The Gemini agent returned an invalid response.");
    }

    if (!response.ok) {
      throw new Error(getErrorText(data));
    }

    if (!data.reply) {
      throw new Error("Gemini did not return a response.");
    }

    return data;
  }

  function getArray(data, possibleKeys = []) {
    if (Array.isArray(data)) return data;

    for (const key of possibleKeys) {
      if (Array.isArray(data?.[key])) return data[key];
    }

    if (Array.isArray(data?.data)) return data.data;
    if (Array.isArray(data?.content)) return data.content;

    return [];
  }

  async function searchRestaurants(city = "", cuisine = "") {
    const args = {};

    if (city.trim()) args.city = city.trim();
    if (cuisine.trim()) args.cuisine = cuisine.trim();

    const result = await callMcp("search_restaurants", args);
    const list = getArray(result, ["restaurants", "results", "items"]);

    setRestaurants(list);
    setSelectedRestaurant(null);
    setMenu([]);

    return list;
  }

  async function getMenu(restaurant) {
    const restaurantId =
      typeof restaurant === "string"
        ? restaurant
        : restaurant?.id ||
          restaurant?.restaurantId ||
          restaurant?.restaurant_id;

    if (!restaurantId) {
      throw new Error("Restaurant ID is missing.");
    }

    const result = await callMcp("get_menu", {
      restaurant_id: String(restaurantId)
    });

    const dishes = getArray(result, ["dishes", "menu", "items"]);

    setSelectedRestaurant(
      typeof restaurant === "string"
        ? { id: restaurant, name: restaurant }
        : restaurant
    );

    setMenu(dishes);

    return dishes;
  }

  async function addDish(dish, quantity = 1) {
    const dishId =
      typeof dish === "string"
        ? dish
        : dish?.id || dish?.dishId || dish?.dish_id;

    if (!dishId) {
      throw new Error("Dish ID is missing.");
    }

    const result = await callMcp("add_to_cart", {
      dish_id: String(dishId),
      quantity: Number(quantity)
    });

    setCart(result);

    return result;
  }

  async function refreshCart() {
    const result = await callMcp("view_cart", {});
    setCart(result);
    return result;
  }

  async function previewOrder() {
    const result = await callMcp("preview_order", {});
    setPreview(result);
    return result;
  }

  async function placeOrder() {
    if (!preview?.confirmationId) {
      throw new Error("Please preview your order before confirming it.");
    }

    const result = await callMcp("place_order", {
      confirmation_id: preview.confirmationId,
      confirm: true
    });

    setLatestOrder(result);
    setPreview(null);

    await refreshCart();

    return result;
  }

  async function trackOrder(id) {
    const result = await callMcp("track_order", {
      order_id: Number(id)
    });

    setLatestOrder(result);

    return result;
  }

  async function cancelOrder(id) {
    if (!id || !Number.isFinite(Number(id))) {
      throw new Error("A valid order ID is required.");
    }

    if (!window.confirm(`Are you sure you want to cancel order ${id}?`)) {
      return null;
    }

    const result = await callMcp("cancel_order", {
      order_id: Number(id)
    });

    setLatestOrder(result);

    return result;
  }

  function formatMoney(value) {
    const number = Number(value);

    if (!Number.isFinite(number)) return "—";

    return `₹${number.toFixed(2)}`;
  }

  function displayName(item) {
    return (
      item?.name ||
      item?.restaurantName ||
      item?.dishName ||
      item?.title ||
      "Unnamed item"
    );
  }

  function displayRestaurantId(item) {
    return item?.id || item?.restaurantId || item?.restaurant_id;
  }

  function displayDishId(item) {
    return item?.id || item?.dishId || item?.dish_id;
  }

  function displayPrice(item) {
    return (
      item?.price ??
      item?.unitPrice ??
      item?.unit_price ??
      item?.displayedPrice ??
      item?.displayed_price
    );
  }

  async function runTask(task) {
    setBusy(true);
    setMessage("");

    try {
      return await task();
    } catch (error) {
      setMessage(error.message);
      addMessage("assistant", `Sorry, that action failed: ${error.message}`);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function handleCommand(event) {
    event.preventDefault();

    const text = command.trim();

    if (!text || busy) return;

    setCommand("");
    setMessage("");

    const history = messages
      .filter(
        (item) =>
          (item.role === "user" || item.role === "assistant") &&
          typeof item.text === "string"
      )
      .slice(-12)
      .map((item) => ({
        role: item.role,
        text: item.text
      }));

    addMessage("user", text);
    setBusy(true);

    try {
      const result = await callAgent(text, history);

      addMessage("assistant", result.reply);

      const toolCalls = Array.isArray(result.toolCalls)
        ? result.toolCalls
        : [];

      if (
        toolCalls.includes("add_to_cart") ||
        toolCalls.includes("view_cart")
      ) {
        await refreshCart().catch(() => {});
      }

      if (toolCalls.includes("get_menu")) {
        const restaurantMatch = text.match(/\bR\d+\b/i);

        if (restaurantMatch) {
          await getMenu(restaurantMatch[0].toUpperCase()).catch(() => {});
        }
      }

      if (toolCalls.includes("track_order")) {
        const orderMatch = text.match(/\border\s*(?:id\s*)?#?(\d+)\b/i);

        if (orderMatch) {
          setOrderId(orderMatch[1]);
          await trackOrder(orderMatch[1]).catch(() => {});
        }
      }
    } catch (error) {
      setMessage(error.message);
      addMessage(
        "assistant",
        `Sorry, I couldn't complete that request. ${error.message}`
      );
    } finally {
      setBusy(false);
    }
  }

  if (!token) {
    return (
      <main className="auth-page">
        <section className="auth-card">
          <div className="brand-mark">TG</div>
          <p className="eyebrow">YOUR FOOD COMPANION</p>
          <h1>Twiggy Genie</h1>
          <p className="muted">
            Discover restaurants, explore menus and order with your
            Gemini-powered food assistant.
          </p>

          <div className="auth-tabs">
            <button
              type="button"
              className={mode === "login" ? "tab active" : "tab"}
              onClick={() => {
                setMode("login");
                setMessage("");
              }}
            >
              Login
            </button>

            <button
              type="button"
              className={mode === "signup" ? "tab active" : "tab"}
              onClick={() => {
                setMode("signup");
                setMessage("");
              }}
            >
              Sign up
            </button>
          </div>

          <form onSubmit={authenticate} className="auth-form">
            {mode === "signup" && (
              <>
                <label>
                  Full name
                  <input
                    required
                    value={authForm.fullName}
                    onChange={(e) =>
                      setAuthForm({
                        ...authForm,
                        fullName: e.target.value
                      })
                    }
                    placeholder="Your name"
                  />
                </label>

                <label>
                  Address
                  <input
                    value={authForm.address}
                    onChange={(e) =>
                      setAuthForm({
                        ...authForm,
                        address: e.target.value
                      })
                    }
                    placeholder="Delivery address"
                  />
                </label>

                <div className="two-fields">
                  <label>
                    City
                    <input
                      value={authForm.city}
                      onChange={(e) =>
                        setAuthForm({
                          ...authForm,
                          city: e.target.value
                        })
                      }
                      placeholder="Bengaluru"
                    />
                  </label>

                  <label>
                    Food preference
                    <select
                      value={authForm.diet}
                      onChange={(e) =>
                        setAuthForm({
                          ...authForm,
                          diet: e.target.value
                        })
                      }
                    >
                      <option value="veg">Vegetarian</option>
                      <option value="nonveg">Non-vegetarian</option>
                      <option value="jain">Jain</option>
                      <option value="eggetarian">Eggetarian</option>
                    </select>
                  </label>
                </div>

                <label>
                  Allergens (comma separated)
                  <input
                    value={authForm.allergens}
                    onChange={(e) =>
                      setAuthForm({
                        ...authForm,
                        allergens: e.target.value
                      })
                    }
                    placeholder="gluten, dairy, peanut"
                  />
                </label>

                <label>
                  Default budget (₹)
                  <input
                    type="number"
                    min="1"
                    max="2000"
                    value={authForm.defaultBudget}
                    onChange={(e) =>
                      setAuthForm({
                        ...authForm,
                        defaultBudget: e.target.value
                      })
                    }
                  />
                </label>
              </>
            )}

            <label>
              Email
              <input
                type="email"
                required
                value={authForm.email}
                onChange={(e) =>
                  setAuthForm({
                    ...authForm,
                    email: e.target.value
                  })
                }
                placeholder="you@example.com"
              />
            </label>

            <label>
              Password
              <input
                type="password"
                required
                minLength={8}
                value={authForm.password}
                onChange={(e) =>
                  setAuthForm({
                    ...authForm,
                    password: e.target.value
                  })
                }
                placeholder="At least 8 characters"
              />
            </label>

            {message && <p className="status-message">{message}</p>}

            <button
              className="primary-button full-button"
              disabled={busy}
            >
              {busy
                ? "Please wait..."
                : mode === "signup"
                  ? "Create account"
                  : "Login"}
            </button>
          </form>
        </section>
      </main>
    );
  }

  return (
    <main className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-mark small-mark">TG</div>
          <div>
            <h1>Twiggy Genie</h1>
            <p>Your Gemini-powered food companion</p>
          </div>
        </div>

        <div className="account-area">
          <span className="user-label">
            {user?.fullName || user?.email || "Signed in"}
          </span>

          <button className="outline-button" onClick={logout}>
            Logout
          </button>
        </div>
      </header>

      <section className="welcome-banner">
        <div>
          <p className="eyebrow">
            HELLO, {user?.fullName || "FOODIE"}
          </p>
          <h2>What are you craving today?</h2>
          <p>
            Discover restaurants, explore dishes and manage your order
            with your AI food assistant.
          </p>
        </div>

        <div className="welcome-icon">🍜</div>
      </section>

      <div className="main-grid">
        <section className="panel assistant-panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">GEMINI + MCP AGENT</p>
              <h2>Chat with Genie</h2>
            </div>

            <span className="online-indicator">● Online</span>
          </div>

          <div className="chat-window">
            {messages.map((item, index) => (
              <div
                className={`chat-message ${item.role}`}
                key={`${index}-${item.role}`}
              >
                <div className="message-avatar">
                  {item.role === "assistant" ? "TG" : "You"}
                </div>

                <div className="message-bubble">
                  <span>{item.text}</span>
                </div>
              </div>
            ))}

            {busy && <p className="thinking">Genie is thinking...</p>}
          </div>

          <form className="chat-input-row" onSubmit={handleCommand}>
            <input
              value={command}
              onChange={(e) => setCommand(e.target.value)}
              placeholder="Ask Genie anything about food..."
              disabled={busy}
            />

            <button
              className="primary-button"
              disabled={busy || !command.trim()}
            >
              Send
            </button>
          </form>

          <div className="quick-actions">
            <button
              onClick={() => runTask(() => searchRestaurants())}
              disabled={busy}
            >
              Find restaurants
            </button>

            <button
              onClick={() => runTask(refreshCart)}
              disabled={busy}
            >
              View cart
            </button>

            <button
              onClick={() => runTask(previewOrder)}
              disabled={busy}
            >
              Preview order
            </button>
          </div>

          {message && <p className="status-message">{message}</p>}
        </section>

        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">DISCOVER</p>
              <h2>Restaurants</h2>
            </div>

            <button
              className="outline-button"
              onClick={() => runTask(() => searchRestaurants())}
              disabled={busy}
            >
              Refresh
            </button>
          </div>

          {restaurants.length === 0 ? (
            <div className="empty-state">
              <span className="empty-icon">🍽️</span>
              <h3>Find your next favourite</h3>
              <p>
                Search using Gemini or use this button to discover
                restaurants.
              </p>

              <button
                className="primary-button"
                onClick={() => runTask(() => searchRestaurants())}
                disabled={busy}
              >
                Search restaurants
              </button>
            </div>
          ) : (
            <div className="restaurant-list">
              {restaurants.map((restaurant, index) => (
                <article
                  className="restaurant-card"
                  key={displayRestaurantId(restaurant) || index}
                >
                  <div className="restaurant-icon">🍴</div>

                  <div className="restaurant-info">
                    <h3>{displayName(restaurant)}</h3>

                    <p>
                      {restaurant.cuisine ||
                        restaurant.cuisineType ||
                        "Restaurant"}
                      {restaurant.city ? ` · ${restaurant.city}` : ""}
                    </p>

                    <small>
                      {restaurant.rating
                        ? `⭐ ${restaurant.rating}`
                        : ""}
                      {restaurant.isOpen === false ? " · Closed" : ""}
                    </small>
                  </div>

                  <button
                    className="small-button"
                    onClick={() => runTask(() => getMenu(restaurant))}
                    disabled={busy}
                  >
                    View menu
                  </button>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">EXPLORE FOOD</p>
              <h2>
                {selectedRestaurant
                  ? `${displayName(selectedRestaurant)} menu`
                  : "Menu"}
              </h2>
            </div>

            {selectedRestaurant && (
              <button
                className="outline-button"
                onClick={() => {
                  setSelectedRestaurant(null);
                  setMenu([]);
                }}
              >
                Close
              </button>
            )}
          </div>

          {menu.length === 0 ? (
            <div className="empty-state compact-empty">
              <span className="empty-icon">🥗</span>
              <h3>No menu selected</h3>
              <p>
                Choose a restaurant and open its menu to see available
                dishes.
              </p>
            </div>
          ) : (
            <div className="dish-list">
              {menu.map((dish, index) => (
                <article
                  className="dish-card"
                  key={displayDishId(dish) || index}
                >
                  <div className="dish-info">
                    <h3>{displayName(dish)}</h3>

                    <p>
                      {dish.description ||
                        dish.category ||
                        "Freshly prepared"}
                    </p>

                    <strong>{formatMoney(displayPrice(dish))}</strong>

                    <small>
                      {dish.vegetarian === true ||
                      dish.isVegetarian === true
                        ? "Vegetarian"
                        : dish.vegetarian === false ||
                            dish.isVegetarian === false
                          ? "Non-vegetarian"
                          : ""}
                      {dish.jainFriendly || dish.jain_friendly
                        ? " · Jain friendly"
                        : ""}
                    </small>
                  </div>

                  <button
                    className="add-button"
                    onClick={() => runTask(() => addDish(dish, 1))}
                    disabled={busy}
                  >
                    + Add
                  </button>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">YOUR SELECTION</p>
              <h2>Shopping cart</h2>
            </div>

            <button
              className="outline-button"
              onClick={() => runTask(refreshCart)}
              disabled={busy}
            >
              Refresh
            </button>
          </div>

          {cart ? (
            <div className="data-panel">
              <pre>{JSON.stringify(cart, null, 2)}</pre>
            </div>
          ) : (
            <div className="empty-state compact-empty">
              <span className="empty-icon">🛒</span>
              <h3>Your cart is waiting</h3>
              <p>Add a dish from a restaurant menu to get started.</p>
            </div>
          )}

          <button
            className="primary-button full-button"
            onClick={() => runTask(previewOrder)}
            disabled={busy}
          >
            Preview my order
          </button>
        </section>

        {preview && (
          <section className="panel order-panel">
            <div className="panel-heading">
              <div>
                <p className="eyebrow">REVIEW BEFORE PLACING</p>
                <h2>Order preview</h2>
              </div>

              <span className="pending-tag">
                Awaiting confirmation
              </span>
            </div>

            <div className="data-panel">
              <pre>{JSON.stringify(preview, null, 2)}</pre>
            </div>

            <p className="confirmation-note">
              Check the items and total above. Your order is not placed
              until you press the confirmation button.
            </p>

            <button
              className="primary-button full-button"
              disabled={busy || !preview.confirmationId}
              onClick={() => runTask(placeOrder)}
            >
              Confirm and place order
            </button>
          </section>
        )}

        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">ORDER MANAGEMENT</p>
              <h2>Track or cancel</h2>
            </div>
          </div>

          <form
            className="track-form"
            onSubmit={(event) => {
              event.preventDefault();

              if (orderId.trim()) {
                runTask(() => trackOrder(orderId));
              }
            }}
          >
            <input
              type="number"
              min="1"
              value={orderId}
              onChange={(event) => setOrderId(event.target.value)}
              placeholder="Enter order ID"
            />

            <button
              className="primary-button"
              disabled={busy || !orderId}
            >
              Track
            </button>
          </form>

          {latestOrder && (
            <>
              <div className="data-panel order-result">
                <pre>{JSON.stringify(latestOrder, null, 2)}</pre>
              </div>

              {String(latestOrder.status || "").toUpperCase() ===
              "CANCELLED" ? (
                <p className="order-cancelled-message">
                  This order has already been cancelled.
                </p>
              ) : (
                <button
                  className="danger-button full-button"
                  onClick={() =>
                    runTask(() =>
                      cancelOrder(
                        latestOrder.orderId ||
                          latestOrder.order_id ||
                          latestOrder.id ||
                          orderId
                      )
                    )
                  }
                  disabled={
                    busy ||
                    !(
                      latestOrder.orderId ||
                      latestOrder.order_id ||
                      latestOrder.id ||
                      orderId
                    )
                  }
                >
                  Cancel this order
                </button>
              )}
            </>
          )}
        </section>
      </div>

      <footer className="footer">
        Twiggy Genie · Restaurant discovery and ordering powered by
        Gemini and MCP
      </footer>
    </main>
  );
}

export default App;