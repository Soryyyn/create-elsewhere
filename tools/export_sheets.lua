local sprite = app.open(app.params.file)
if sprite.colorMode ~= ColorMode.RGB then
  app.command.ChangePixelFormat { format = "rgb" }
end
local name = app.fs.fileTitle(app.params.file)

local looks
for _, layer in ipairs(sprite.layers) do
  if layer.isGroup and layer.name == "looks" then looks = layer end
end

local function save(title, frames)
  local page = Image(sprite.width, sprite.height * frames, ColorMode.RGB)
  for i = 1, frames do
    local picture = Image(sprite.width, sprite.height, ColorMode.RGB)
    picture:drawSprite(sprite, i)
    page:drawImage(picture, Point(0, sprite.height * (i - 1)), 255, BlendMode.SRC)
  end
  page:saveAs(app.fs.joinPath(app.params.to, title .. ".png"))
end

local function length(layer)
  local last = 1
  for _, cel in ipairs(layer.cels or {}) do last = math.max(last, cel.frameNumber) end
  for _, inner in ipairs(layer.isGroup and layer.layers or {}) do last = math.max(last, length(inner)) end
  return last
end

if looks then looks.isVisible = false end
save(name, looks and 1 or #sprite.frames)
if looks then
  looks.isVisible = true
  for _, look in ipairs(looks.layers) do
    for _, other in ipairs(looks.layers) do other.isVisible = other == look end
    save(name .. "_" .. look.name, length(look))
  end
end
