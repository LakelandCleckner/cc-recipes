-- invcrafter: crafting-turtle helper for the inv app (CC: Tweaked 1.120.x)
-- The inv computer puts ingredients into this turtle's 3x3 grid (slots 1-3, 5-7, 9-11)
-- through the RS Bridge, asks it to craft over rednet, then takes everything back.
-- Run:  invcrafter           (start)
--       invcrafter startup   (start automatically whenever the turtle boots)
local VERSION = "1.0"
local PROTO = "inv_crafter"

local args = { ... }
if args[1] == "startup" then
  local f = fs.open("startup.lua", "w")
  f.write('shell.run("invcrafter")\n'); f.close()
  print("startup.lua written. invcrafter starts on boot.")
end

if not turtle then error("invcrafter must run on a turtle", 0) end
if not turtle.craft then
  error("This turtle has no crafting table. Craft a Crafting Turtle (turtle + crafting table).", 0)
end

-- open every modem; remember our name on the wired network
local netName
for _, side in ipairs(redstone.getSides()) do
  if peripheral.hasType(side, "modem") then
    if not rednet.isOpen(side) then rednet.open(side) end
    local m = peripheral.wrap(side)
    if m.getNameLocal and not m.isWireless() then netName = netName or m.getNameLocal() end
  end
end
if not rednet.isOpen() then
  error("No modem. Put a wired modem on this turtle, cable it to the inv computer's network and right-click it.", 0)
end
rednet.host(PROTO, "crafter" .. os.getComputerID())

local function slots()
  local out = {}
  for i = 1, 16 do
    local d = turtle.getItemDetail(i)
    if d then out[#out + 1] = { slot = i, name = d.name, count = d.count } end
  end
  return out
end

local crafted = 0
local function show(msg)
  term.clear(); term.setCursorPos(1, 1)
  print("invcrafter " .. VERSION .. "  (id " .. os.getComputerID() .. ")")
  print("Network name: " .. tostring(netName or "none (no wired modem?)"))
  print("Crafts done: " .. crafted)
  print("")
  print(msg or "Waiting for the inv computer...")
  print("")
  print("Keep slots empty. Ctrl+T stops.")
end
show()

while true do
  local from, msg = rednet.receive(PROTO)
  if type(msg) == "table" and msg.op then
    local reply = { seq = msg.seq, ok = true, id = os.getComputerID(), name = netName, version = VERSION }
    if msg.op == "hello" then
      reply.slots = slots()
      show("Linked with computer " .. from)
    elseif msg.op == "list" then
      reply.slots = slots()
    elseif msg.op == "craft" then
      turtle.select(16)                       -- results land in slot 16 first
      local ok, err = turtle.craft(tonumber(msg.n) or 64)
      turtle.select(1)
      reply.ok = ok; reply.err = err
      reply.slots = slots()
      if ok then crafted = crafted + (tonumber(msg.n) or 0) end
      show(ok and ("Crafted " .. tostring(msg.label or "?")) or ("Craft failed: " .. tostring(err)))
    else
      reply.ok = false; reply.err = "unknown op " .. tostring(msg.op)
    end
    rednet.send(from, reply, PROTO)
  end
end
