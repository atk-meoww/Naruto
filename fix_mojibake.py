import sys
import codecs

def fix_file(filepath):
    try:
        with open(filepath, 'r', encoding='utf-8') as f:
            content = f.read()
        
        # Windows-1258 is the Vietnamese ANSI codepage
        # PowerShell read UTF-8 bytes as Windows-1258, then wrote as UTF-8
        # We reverse this by getting the Windows-1258 bytes and decoding as UTF-8
        bytes_1258 = content.encode('cp1258', errors='ignore')
        
        fixed_content = bytes_1258.decode('utf-8', errors='ignore')
        
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(fixed_content)
        print("Fixed " + filepath)
    except Exception as e:
        print("Error on " + filepath + ": " + str(e))

fix_file(r"src\main\java\com\naruto\jutsu\JutsuManager.java")
fix_file(r"src\main\java\com\naruto\transform\TransformManager.java")
fix_file(r"src\main\java\com\naruto\listeners\NarutoListener.java")
