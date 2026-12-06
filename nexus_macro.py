import subprocess
import time
from PIL import Image
import pytesseract
import sys

def run_macro(target_text):
    print(f"🚀 Запускаю макрос для поиска '{target_text}'...")
    
    # 1. Открываем приложение Oma Launcher
    print("1. Открываю Oma Launcher...")
    subprocess.run(["adb", "shell", "monkey", "-p", "dev.omalauncher", "1"], stdout=subprocess.DEVNULL)
    time.sleep(3) # Даем приложению время загрузиться (Termux уйдет на фон)

    # 2. Делаем скриншот
    print("2. Делаю скриншот экрана...")
    with open("screen.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)

    # 3. Ищем текст
    print("3. Распознаю текст (OCR)...")
    img = Image.open("screen.png")
    data = pytesseract.image_to_data(img, output_type=pytesseract.Output.DICT, lang="rus+eng")
    
    found = False
    for i in range(len(data['text'])):
        text = data['text'][i].strip()
        if target_text.lower() in text.lower():
            x = data['left'][i] + data['width'][i] // 2
            y = data['top'][i] + data['height'][i] // 2
            print(f"✅ Нашел '{text}' в координатах ({x}, {y}). Тапаю!")
            subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)])
            found = True
            break
            
    if not found:
        print(f"❌ Текст '{target_text}' не найден на экране.")
        visible = [t for t in data['text'] if len(t.strip()) > 2]
        print(f"👀 Я вижу на экране: {', '.join(visible[:15])}")
        return

    # 4. Ждем и делаем второй скриншот (проверка)
    print("4. Жду 2 секунды и делаю контрольный снимок...")
    time.sleep(2)
    with open("screen_after.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
        
    print("✅ Макрос успешно выполнен! Проверь экран планшета.")

if __name__ == "__main__":
    if len(sys.argv) > 1:
        run_macro(" ".join(sys.argv[1:]))
