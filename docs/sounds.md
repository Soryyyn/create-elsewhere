# Sounds

## Where they come from

Big moments (a comet's strike, a gust, a mob freezing) get sounds made with ElevenLabs, not vanilla sounds played
lower. The user makes the takes in ElevenLabs' web app, four at a time, from prompts we write together. Every event gets
three or four variants from those takes, so it never sounds the same twice. The exceptions are a loop that
plays without a break, such as the wind, and the Voidport, where the user wanted only the best take for each moment
(the game varies its pitch by 3%). Small things can keep vanilla sounds.

ElevenLabs is on the free plan: its sounds may not be used commercially, and what is published has to name
"elevenlabs.io" or "11.ai" in its title. The README and the mod's description (`fabric.mod.json`) give the
credit. The user wants it left out of release titles and notes.

## Writing a prompt

- One prompt is one sound. ElevenLabs advises making the parts of a longer event one by one and combining them, so ask
  for a whoosh and a boom, not for an implosion with both. The game plays them together.
- Use a take nearly as it is. The Voidport's first versions had takes laid over themselves and pitches changed by up to
  20%, and the user found them weird.
- Name a thing people have recorded: a submarine hull, an airlock, magnets. Do not explain what our machine does.
- Say what is heard, not what is not.
- Ask for 2 to 4 seconds, even if the game needs half a second, and cut it. The first take we asked to be 0.7 seconds
  long was nearly silent for 0.3 of them.
- Prompt influence at its default of 30%, and the model SFX v3 where it can be picked.

## Making a take into a sound

1. Cut the silence at the end, and fade out the last moment so it does not click.
   A loop, such as the falling comet, has no end to cut: crossfade its last half second into its start
   (`afade` with `curve=qsin` both ways, then `amix`), so it runs on without a click.
   A sound the game plays at a moment, such as a gust with its jolt, must not start with silence: cut it.
2. Bring the takes of one event to the same loudness, with peaks just under 0 dB. Compare them with
   `ffmpeg -i x.ogg -af volumedetect -f null -`.
3. Write Ogg Vorbis, mono, 44.1 kHz, quality 4. ElevenLabs takes are stereo, and their two sides often cancel
   each other when mixed: then keep only the louder side (`pan=mono|c0=c1`). Minecraft only places mono sounds in the world. A loop that plays
   around the player (`WindSound`, relative and without attenuation) may be stereo.

The system `ffmpeg` has no `libvorbis` and `afconvert` cannot write Vorbis. Use the ffmpeg that comes with
imageio-ffmpeg:

```bash
FF=$(uvx --from imageio-ffmpeg python -c "import imageio_ffmpeg; print(imageio_ffmpeg.get_ffmpeg_exe())")
"$FF" -i take.mp3 -ac 1 -ar 44100 -c:a libvorbis -q:a 4 sound.ogg
```

## Wiring it up

- Files go to `assets/create_elsewhere/sounds/<kind>/<thing>/`, and the event to `sounds.json` and
  `ElsewhereSounds`.
- Every event the player hears gets a subtitle. Put it in `SOUNDS` in `tools/weather_data.py`, which writes it to
  `en_us.json`.
