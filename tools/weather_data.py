"""Writes the names and subtitles of the End's weather, and what is left where a big comet strikes.
Run: python3 -B -I tools/weather_data.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from resources import ID, name, write  # noqa: E402

WEATHERS = {'clear': 'Clear', 'comet_shower': 'Comet Shower', 'pressure_wind': 'Pressure Wind', 'black_frost': 'Black Frost'}
SOUNDS = {
    'entity.comet.strike': 'Comet strikes', 'entity.comet.burst': 'Comet bursts', 'entity.comet.fall': 'Comet falls',
    'weather.black_frost.freezes': 'Mob freezes', 'weather.black_frost.thaws': 'Mob breaks out of the ice',
    'weather.comet_shower.nears': 'Thunder rolls far off', 'weather.pressure_wind.nears': 'Pressure drops',
    'weather.black_frost.nears': 'Ice cracks far off', 'weather.pressure_wind.breath': 'Wind draws in', 'weather.pressure_wind.gust': 'Gust blows'}


if __name__ == '__main__':
    name({f'entity.{ID}.comet': 'Comet', f'commands.{ID}.weather': 'The weather of the End is now: %s',
          **{f'{ID}.weather.{weather}': text for weather, text in WEATHERS.items()},
          **{f'{ID}.subtitles.{sound}': text for sound, text in SOUNDS.items()}})
    write(f'data/{ID}/loot_table/gameplay/comet.json', {
        'type': 'minecraft:gift',
        'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:random_chance', 'chance': 0.05},
                   'entries': [{'type': 'minecraft:item', 'name': 'minecraft:packed_ice'}]}],
        'random_sequence': f'{ID}:gameplay/comet'})
