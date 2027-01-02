"""Takes the translations of the original mod for every text of the port that is the same in English.

Usage: python tools/convert_lang.py <folder of the original lang files> <en_us.json of the port> <folder for the results>
"""
import collections
import json
import pathlib
import re
import sys

KINDS = {'item': ('item', 'tile'), 'block': ('tile', 'item'), 'npc': ('entity',), 'entity': ('entity',), 'key': ('key', 'keybind'), 'research': ('research',)}


def read(path):
	texts = {}
	for line in path.read_text(encoding='utf-8-sig').splitlines():
		if '=' in line and not line.startswith('#'):
			key, text = line.split('=', 1)
			texts[key.strip()] = text.strip()
	return texts


def plain(text):
	return re.sub(r'[\s.:!]+$', '', re.sub(r'§.', '', text)).strip().lower()


def main():
	original, port, target = map(pathlib.Path, sys.argv[1:])
	english = read(original / 'en_US.lang')
	by_text = collections.defaultdict(list)
	for key, text in english.items():
		by_text[plain(text)].append(key)
	wanted = json.loads(port.read_text(encoding='utf-8'))
	target.mkdir(parents=True, exist_ok=True)
	for file in sorted(original.glob('*.lang')):
		if file.stem == 'en_US':
			continue
		translated = read(file)
		result = {}
		for key, text in wanted.items():
			kinds = KINDS.get(key.split('.')[0], ())
			candidates = sorted(by_text.get(plain(text), []), key=lambda old: old.split('.')[0] not in kinds)
			for old in candidates:
				found = translated.get(old, '')
				if found and found != english[old] and found.count('%') == text.count('%') and '?' * 3 not in found:
					result[key] = found
					break
		if result:
			(target / (file.stem.lower() + '.json')).write_text(json.dumps(result, ensure_ascii=False, indent=2, sort_keys=True) + '\n', encoding='utf-8', newline='\n')
		print(file.stem, len(translated), 'texts,', len(result), 'of', len(wanted), 'used')


main()
