import subprocess
import sys
from PIL import Image
import pytesseract

def tap_now(target_text):
    print(f"📸 Делаю скриншот...")
    with open("screen.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)

    print(f"🔍 Ищу '{target_text}'...")
    img = Image.open("screen.png")
    data = pytesseract.image_to_data(img, output_type=pytesseract.Output.DICT, lang="rus+eng")
    
    for i in range(len(data['text'])):
        text = data['text'][i].strip()
        if target_text.lower() in text.lower():
            x = data['left'][i] + data['width'][i] // 2
            y = data['top'][i] + data['height'][i] // 2
            print(f"✅ Нашел '{text}' в координатах ({x}, {y}). Нажимаю!")
            subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)])
            return
            
    print(f"❌ Не нашел '{target_text}'.")
    visible = [t for t in data['text'] if len(t.strip()) > 2]
    print(f"👀 Я вижу на экране: {', '.join(visible[:20])}")

if __name__ == "__main__":
    if len(sys.argv) > 1:
        tap_now(" ".join(sys.argv[1:]))
