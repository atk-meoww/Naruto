def uncorrupt_string(s):
    original = s
    for i in range(3):
        try:
            b = bytearray()
            for char in s:
                try:
                    b.extend(char.encode('cp1252'))
                except UnicodeEncodeError:
                    if ord(char) < 256:
                        b.append(ord(char))
                    else:
                        raise ValueError("Not CP1252 compatible")
            
            decoded = b.decode('utf-8')
            if decoded == s:
                break
            s = decoded
        except Exception as e:
            # print("Broke at layer", i, e)
            break
    return s

with open(r"src\main\java\com\naruto\jutsu\JutsuManager.java", 'r', encoding='utf-8') as f:
    content = f.read()

print("Original contains 'BiÃ¡Â»â€¡t':", 'BiÃ¡Â»â€¡t' in content)
fixed = uncorrupt_string('BiÃ¡Â»â€¡t')
print("Test 'BiÃ¡Â»â€¡t' ->", fixed)

# Let's test the chunk logic
def is_cp1252(c):
    try:
        c.encode('cp1252')
        return True
    except UnicodeEncodeError:
        return ord(c) < 256

chunks = []
current_chunk = []
for char in content[:1000]: # just test first 1000 chars
    if is_cp1252(char):
        current_chunk.append(char)
    else:
        if current_chunk:
            chunks.append(("".join(current_chunk), True))
            current_chunk = []
        chunks.append((char, False))
if current_chunk:
    chunks.append(("".join(current_chunk), True))

print("First chunk uncorrupted:", uncorrupt_string(chunks[0][0])[:50])

