import { createMiddleware } from "hono/factory";
import { verifyJwt } from "../lib/auth";
import type { AppVariables, Env } from "../types";

export const requireAuth = createMiddleware<{
  Bindings: Env;
  Variables: AppVariables;
}>(async (c, next) => {
  const header = c.req.header("Authorization");
  if (!header?.startsWith("Bearer ")) {
    return c.json({ error: "unauthorized" }, 401);
  }
  const token = header.slice(7).trim();
  const user = await verifyJwt(token, c.env.JWT_SECRET);
  if (!user) {
    return c.json({ error: "invalid_token" }, 401);
  }
  c.set("user", user);
  await next();
});
