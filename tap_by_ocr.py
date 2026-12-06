import subprocess
import sys
from PIL import Image
import pytesseract
import time

def tap_ocr(target_text):
    print(f"⏳ У тебя есть 3 секунды, чтобы открыть нужный экран на планшете...")
    time.sleep(3)
    
    print(f"📸 Делаю скриншот экрана...")
    # Правильный способ сделать скриншот через adb
    with open("screen.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
    
    print(f"🔍 Ищу текст '{target_text}' на картинке...")
    img = Image.open("screen.png")
    
    # Распознаем текст
    data = pytesseract.image_to_data(img, output_type=pytesseract.Output.DICT, lang="rus+eng")
    
    found = False
    for i in range(len(data['text'])):
        text = data['text'][i].strip()
        if target_text.lower() in text.lower():
            x = data['left'][i] + data['width'][i] // 2
            y = data['top'][i] + data['height'][i] // 2
            print(f"✅ Нашел '{text}' в координатах ({x}, {y}). Нажимаю!")
            subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)])
            found = True
            break
            
    if not found:
        print(f"❌ Текст '{target_text}' не найден на картинке.")
        visible = [t for t in data['text'] if len(t.strip()) > 2]
        print(f"👀 Я вижу на экране: {', '.join(visible[:15])}")

if __name__ == "__main__":
    if len(sys.argv) > 1:
        tap_ocr(" ".join(sys.argv[1:]))
