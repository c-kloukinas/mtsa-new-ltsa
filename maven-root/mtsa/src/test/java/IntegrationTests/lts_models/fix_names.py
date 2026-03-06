import os
import re

FOLDER_PATH = os.path.dirname(os.path.abspath(__file__))

def fix_lts_files(folder):
    print(f"Scanning {folder} for lowercase process names...\n")

    for filename in os.listdir(folder):
        if not (filename.endswith(".lts") or filename.endswith(".fsp")):
            continue

        filepath = os.path.join(folder, filename)
        with open(filepath, 'r') as f:
            content = f.read()

        # Regex: Finds lines starting with optional ||, followed by a lowercase word and an '='
        # Example matches: "iter_4_states =" or "||main_process ="
        pattern = r"^(\|\|)?([a-z][a-zA-Z0-9_]*)\s*="
        matches = list(re.finditer(pattern, content, re.MULTILINE))

        if not matches:
            continue

        new_content = content
        for match in matches:
            old_name = match.group(2)
            # Capitalize the first letter strictly
            new_name = old_name[0].upper() + old_name[1:]

            # Replace using word boundaries (\b) so we don't accidentally rename actions
            new_content = re.sub(rf"\b{old_name}\b", new_name, new_content)
            print(f"  -> Fixed '{old_name}' to '{new_name}' in {filename}")

        # Overwrite the file with the corrected FSP syntax
        with open(filepath, 'w') as f:
            f.write(new_content)

    print("\nAll files processed successfully!")

if __name__ == "__main__":
    fix_lts_files(FOLDER_PATH)