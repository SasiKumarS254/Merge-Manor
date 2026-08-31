import os
from pathlib import Path

try:
    from docx import Document
    from docx.shared import Inches, Pt
    from docx.enum.text import WD_ALIGN_PARAGRAPH
except Exception as e:
    raise SystemExit("python-docx is required. Run: pip install python-docx")

DOCX_PATH = r"C:\Users\DELL\Merge Manor\java reviw (1).docx"
SRC_ROOT = Path(r"C:\Users\DELL\Merge Manor\src\main\java")

# Locate screenshots
screenshots = [
    {
        "path": r"C:\Users\DELL\Merge Manor\capstone_evidence\08_running_build.png",
        "title": "Main Menu Screen",
        "caption": "Figure B.1: Main Menu Screen showing player registration, settings, achievements, statistics, and game launch options.",
        "desc": "This screenshot displays the main menu interface of Merge Manor, representing the initial user entry point where players can register/login, adjust settings, and view achievements and global statistics."
    },
    {
        "path": r"C:\Users\DELL\Merge Manor\capstone_evidence\03_game_ui.png",
        "title": "Stage Selection Screen",
        "caption": "Figure B.2: Stage and Level Selection Screen displaying unlocked progress and stage configurations.",
        "desc": "This screenshot displays the level and stage select screen, allowing players to view their progress, see high scores/ratings per stage, and choose their active puzzle level."
    },
    {
        "path": r"C:\Users\DELL\Merge Manor\capstone_evidence\09_real_test_output.png",
        "title": "Gameplay Screen",
        "caption": "Figure B.3: Gameplay Screen showing active merge board, objectives, move limit, and progress bar.",
        "desc": "This screenshot shows the active gameplay interface, featuring the custom 6x6 merge board grid, goal items tracker, score updates, move limit indicator, progress bars, and merge/hint system controls."
    }
]

if Path(DOCX_PATH).exists():
    doc = Document(DOCX_PATH)
else:
    doc = Document()
    doc.add_paragraph("NOTE: Original file not found; created new document.")

# --- Appendix B: Screenshots ---
try:
    doc.add_page_break()
except Exception:
    pass

h_app_b = doc.add_heading('Appendix B: Screenshot of the Game Running', level=1)
h_app_b.paragraph_format.space_before = Pt(12)
h_app_b.paragraph_format.space_after = Pt(12)

for i, ss in enumerate(screenshots):
    p_title = doc.add_heading(f"B.{i+1} {ss['title']}", level=2)
    p_title.paragraph_format.space_before = Pt(6)
    p_title.paragraph_format.space_after = Pt(6)
    
    p_desc = doc.add_paragraph(ss['desc'])
    p_desc.paragraph_format.space_after = Pt(6)
    
    img_path = Path(ss['path'])
    if img_path.exists():
        try:
            p_img = doc.add_paragraph()
            p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_img.paragraph_format.space_before = Pt(6)
            p_img.paragraph_format.space_after = Pt(4)
            run_img = p_img.add_run()
            run_img.add_picture(str(img_path), width=Inches(5.8))
            
            p_cap = doc.add_paragraph()
            p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_cap.paragraph_format.space_after = Pt(12)
            run_cap = p_cap.add_run(ss['caption'])
            run_cap.italic = True
            run_cap.font.size = Pt(9.5)
        except Exception as e:
            doc.add_paragraph(f'Could not insert image {img_path.name}: {e}')
    else:
        doc.add_paragraph(f'Screenshot not found at {img_path}')

# --- Appendix C: Source Code ---
try:
    doc.add_page_break()
except Exception:
    pass

h_app_c = doc.add_heading('Appendix C: Source Code', level=1)
h_app_c.paragraph_format.space_before = Pt(12)
h_app_c.paragraph_format.space_after = Pt(12)

if SRC_ROOT.exists():
    java_files = []
    for root, dirs, files in os.walk(SRC_ROOT):
        for f in files:
            if f.endswith('.java'):
                full_path = Path(root) / f
                rel_path = full_path.relative_to(SRC_ROOT.parent.parent.parent) # src/main/java/...
                java_files.append((rel_path, full_path))
                
    # Sort files alphabetically by relative path
    java_files.sort(key=lambda x: str(x[0]))
    
    doc.add_paragraph(f"This appendix contains the complete source code for all {len(java_files)} Java classes in the Merge Manor project.")
    
    for idx, (rel_path, full_path) in enumerate(java_files):
        p_file = doc.add_heading(f"C.{idx+1} {rel_path.name} ({rel_path.as_posix()})", level=2)
        p_file.paragraph_format.keep_with_next = True
        p_file.paragraph_format.space_before = Pt(12)
        p_file.paragraph_format.space_after = Pt(6)
        
        try:
            with open(full_path, 'r', encoding='utf-8') as fh:
                code_content = fh.read()
                
            p_code = doc.add_paragraph()
            p_code.paragraph_format.space_before = Pt(3)
            p_code.paragraph_format.space_after = Pt(3)
            p_code.paragraph_format.line_spacing = 1.05
            
            # Use Consolas for code, set size to 8.0 pt
            run_code = p_code.add_run(code_content)
            run_code.font.name = 'Consolas'
            run_code.font.size = Pt(8.0)
            
        except Exception as e:
            p_err = doc.add_paragraph(f'Could not read file {rel_path}: {e}')
            p_err.runs[0].font.color.rgb = (255, 0, 0)
else:
    doc.add_paragraph(f'Source folder not found: {SRC_ROOT}')

# Save (overwrite original)
try:
    doc.save(DOCX_PATH)
    print('Report updated successfully:', DOCX_PATH)
except Exception as e:
    print('Failed to save report:', e)
