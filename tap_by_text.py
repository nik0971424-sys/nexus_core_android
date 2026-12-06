import subprocess
import xml.etree.ElementTree as ET
import sys
import re
import time

def tap_text(target_text):
    print(f"⏳ У тебя есть 5 секунд, чтобы переключиться на Oma Launcher и открыть меню тем...")
    time.sleep(5)  # Ждем 5 секунд
    
    print(f"Ищу элемент: '{target_text}'...")
    
    # Делаем дамп
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"], stdout=subprocess.DEVNULL)
    try:
        xml_data = subprocess.check_output(["adb", "shell", "cat", "/sdcard/ui.xml"]).decode("utf-8")
        root = ET.fromstring(xml_data)
    except Exception as e:
        print("Ошибка чтения разметки:", e)
        return

    found_texts = []
    for node in root.iter():
        text = node.attrib.get('text', '').strip()
        desc = node.attrib.get('content-desc', '').strip()
        
        if text: found_texts.append(text)
        if desc: found_texts.append(desc)

        if target_text.lower() in text.lower() or target_text.lower() in desc.lower():
            bounds = node.attrib.get('bounds', '')
            match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
            
            if match:
                x1, y1, x2, y2 = map(int, match.groups())
                x_center = (x1 + x2) // 2
                y_center = (y1 + y2) // 2
                print(f"✅ Нажимаю на '{text or desc}' в координатах ({x_center}, {y_center})")
                subprocess.run(["adb", "shell", "input", "tap", str(x_center), str(y_center)])
                return True
                
    print(f"❌ Элемент '{target_text}' не найден на экране.")
    print(f"👀 Вот текст, который скрипт видит прямо сейчас: {', '.join(set(found_texts[:20]))}")
    return False

if __name__ == "__main__":
    if len(sys.argv) > 1:
        tap_text(" ".join(sys.argv[1:]))
