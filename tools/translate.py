"""Writes the Spanish and Portuguese texts from the lists in tools/lang.

Usage: python tools/translate.py <en_us.json of the port> <folder for the results>
"""
import json
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).parent / 'lang'
FILES = (('es_es', 'es_mx', 'es_ar', 'es_cl', 'es_uy', 'es_ve', 'es_ec'), ('pt_br', 'pt_pt'))


def read(name):
	sections, current = {}, None
	for line in (HERE / name).read_text(encoding='utf-8').splitlines():
		if not line or line.startswith('#'):
			continue
		if line.startswith('[') and line.endswith(']'):
			current = sections.setdefault(line[1:-1], {})
			continue
		parts = line.split('=')
		if len(parts) != 3:
			raise ValueError(name + ': ' + line)
		current[parts[0]] = parts[1:]
	return sections


def item_texts(sections):
	result = {}
	for text, translated in sections['texts'].items():
		slot = re.search(r'\{(\w+)}', text)
		if not slot:
			result[text] = translated
			continue
		for word, words in sections[slot[1]].items():
			result.setdefault(text.replace(slot[0], word), [t.replace(slot[0], w) for t, w in zip(translated, words)])
	return {**result, **{k: v for k, v in sections['texts'].items() if '{' not in k}}


def npc(text, sections):
	text = text.strip()
	if text in sections['whole']:
		return sections['whole'][text]
	if text in sections['names']:
		return sections['names'][text]
	for faction in sorted(sections['factions'], key=len, reverse=True):
		role = sections['names'].get(text[len(faction) + 1:]) if text.startswith(faction + ' ') else None
		if role:
			return [r + ' ' + f for r, f in zip(role, sections['factions'][faction])]
	return None


def main():
	english = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf-8'))
	target = pathlib.Path(sys.argv[2])
	npcs, items = read('npcs.txt'), item_texts(read('items.txt'))
	screens = {prefix.replace('~', 'ancientwarfare') + key: v for prefix, texts in read('screens.txt').items() for key, v in texts.items()}
	by_text = {**{english[k]: v for k, v in screens.items() if k in english}, **items}
	missing, results = [], ({}, {})
	for key, text in english.items():
		found = npc(text, npcs) if key.startswith('npc.') else [text, text] if text == '%s' else screens.get(key) or by_text.get(text)
		if not found:
			missing.append(key + '=' + text)
			continue
		for result, translated in zip(results, found):
			if re.findall(r'%\S', text) != re.findall(r'%\S', translated) and text.count('%') != translated.count('%'):
				raise ValueError(key + ': ' + translated)
			result[key] = translated
	unknown = [k for k in screens if k not in english]
	for names, result in zip(FILES, results):
		for name in names:
			(target / (name + '.json')).write_text(json.dumps(result, ensure_ascii=False, indent=2, sort_keys=True) + '\n', encoding='utf-8', newline='\n')
	print(len(results[0]), 'of', len(english), 'translated. Missing:', *missing, sep='\n')
	print('Not in the port:', *unknown, sep='\n')


main()
