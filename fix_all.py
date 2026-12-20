import os
import glob
import re

def uncorrupt_string(s):
    # Try to uncorrupt a string that might be single, double, or triple corrupted.
    original = s
    for _ in range(3):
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
        except Exception:
            break
    return s

def fix_file(filepath):
    try:
        with open(filepath, 'r', encoding='utf-8') as f:
            content = f.read()
            
        # Split by common delimiters so we process word by word or token by token
        tokens = re.split(r'([ \n\t\r{}()\[\]<>:;,.="\'?!/+*-|])', content)
        
        fixed_content = ""
        for token in tokens:
            if not token:
                continue
            # If the token contains only ASCII, it won't change anyway, but it's safe to skip it.
            if all(ord(c) < 128 for c in token):
                fixed_content += token
            else:
                fixed_content += uncorrupt_string(token)
                
        if fixed_content != content:
            with open(filepath, 'w', encoding='utf-8') as f:
                f.write(fixed_content)
            print(f"Fixed {filepath}")
            
    except Exception as e:
        print(f"Error on {filepath}: {e}")

for f in glob.glob("src/**/*.java", recursive=True):
    fix_file(f)
