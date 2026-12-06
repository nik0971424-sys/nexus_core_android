import subprocess
from PIL import Image
import pytesseract

def scan_screen():
    print("📸 Сканирую экран...")
    with open("screen.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
        
    img = Image.open("screen.png")
    data = pytesseract.image_to_data(img, output_type=pytesseract.Output.DICT, lang="rus+eng")
    
    texts = []
    for i in range(len(data['text'])):
        text = data['text'][i].strip()
        if len(text) > 2:  # Игнорируем мусор
            texts.append(text)
            
    result = " | ".join(texts)
    with open("scan_result.txt", "w") as f:
        f.write(result)
    print(f"✅ Готово! Распознано элементов: {len(texts)}")
    print(f"📝 Текст сохранен в scan_result.txt")

if __name__ == "__main__":
    scan_screen()
