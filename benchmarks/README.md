# OCR Benchmarking Guide

## Overview
This directory contains tools and scripts for benchmarking OCR performance using Tesseract with various preprocessing techniques. The benchmarks measure Character Error Rate (CER) and extraction accuracy for key document fields.

## Dataset Preparation

### 1. Assembling a Test Dataset (50-200 documents)

Create a directory structure for your test dataset:
```
benchmarks/
├── dataset/
│   ├── passports/
│   │   ├── img_001.jpg
│   │   ├── img_002.jpg
│   │   └── ...
│   ├── id_cards/
│   │   ├── img_001.jpg
│   │   ├── img_002.jpg
│   │   └── ...
│   └── ground_truth/
│       ├── img_001.txt  # Ground truth text for img_001.jpg
│       ├── img_002.txt
│       └── ...
```

### 2. Dataset Sources
- **Public datasets**: MIDV-500, MIDV-2019 (document images)
- **Synthetic data**: Generate using tools like SynthText
- **Manual collection**: Scan sample documents (ensure privacy compliance)

### 3. Ground Truth Preparation
For each document image, create a corresponding `.txt` file with:
- Full OCR text
- Structured fields in JSON format:
```json
{
  "name": "JOHN ROBERT SMITH",
  "dob": "15 MAR 1985",
  "document_number": "123456789",
  "full_text": "..."
}
```

## Tesseract Commands

### Basic OCR
```bash
tesseract input.jpg output -l eng --oem 1 --psm 6
```

### With Preprocessing
```bash
# Deskew and denoise using ImageMagick
convert input.jpg -deskew 40% -despeckle preprocessed.jpg
tesseract preprocessed.jpg output -l eng --oem 1 --psm 3

# Binarization
convert input.jpg -threshold 50% binarized.jpg
tesseract binarized.jpg output -l eng --oem 1 --psm 6

# Combined preprocessing
convert input.jpg \
  -resize 300% \
  -deskew 40% \
  -despeckle \
  -sharpen 0x1 \
  -threshold 60% \
  preprocessed.jpg
tesseract preprocessed.jpg output -l eng --oem 1 --psm 3
```

### PSM Modes for Documents
- PSM 3: Fully automatic page segmentation (default)
- PSM 6: Uniform block of text
- PSM 11: Sparse text (good for ID cards)

## Benchmark Scripts

### 1. run_benchmark.sh (Pseudocode)
```bash
#!/bin/bash
# Benchmark script for OCR accuracy testing

DATASET_DIR="dataset"
OUTPUT_DIR="results"
RESULTS_FILE="results.csv"

# Initialize results file
echo "image,preprocessing,cer,word_accuracy,field_accuracy,time_ms" > $RESULTS_FILE

# Function to calculate CER
calculate_cer() {
    ground_truth=$1
    ocr_output=$2
    # Use Python script for CER calculation
    python calculate_metrics.py "$ground_truth" "$ocr_output"
}

# Process each image
for image in $DATASET_DIR/*/*.{jpg,png}; do
    basename=$(basename $image .${image##*.})
    ground_truth="$DATASET_DIR/ground_truth/${basename}.txt"
    
    # Test different preprocessing methods
    for preprocessing in "none" "deskew" "binarize" "combined"; do
        start_time=$(date +%s%N)
        
        case $preprocessing in
            "none")
                tesseract $image $OUTPUT_DIR/${basename}_none -l eng --oem 1 --psm 6
                ;;
            "deskew")
                convert $image -deskew 40% temp.jpg
                tesseract temp.jpg $OUTPUT_DIR/${basename}_deskew -l eng --oem 1 --psm 6
                ;;
            "binarize")
                convert $image -threshold 50% temp.jpg
                tesseract temp.jpg $OUTPUT_DIR/${basename}_binarize -l eng --oem 1 --psm 6
                ;;
            "combined")
                convert $image -resize 300% -deskew 40% -despeckle -threshold 60% temp.jpg
                tesseract temp.jpg $OUTPUT_DIR/${basename}_combined -l eng --oem 1 --psm 3
                ;;
        esac
        
        end_time=$(date +%s%N)
        time_ms=$(((end_time - start_time) / 1000000))
        
        # Calculate metrics
        metrics=$(calculate_cer "$ground_truth" "$OUTPUT_DIR/${basename}_${preprocessing}.txt")
        
        # Append to results
        echo "$basename,$preprocessing,$metrics,$time_ms" >> $RESULTS_FILE
    done
done

echo "Benchmark complete. Results saved to $RESULTS_FILE"
```

### 2. calculate_metrics.py (Pseudocode)
```python
#!/usr/bin/env python3
"""
Calculate OCR metrics: CER, Word Accuracy, Field Extraction Accuracy
"""

import sys
import json
import re
from difflib import SequenceMatcher

def calculate_cer(ground_truth, ocr_output):
    """Calculate Character Error Rate"""
    # Normalize text
    gt = ground_truth.lower().strip()
    ocr = ocr_output.lower().strip()
    
    # Calculate edit distance
    matcher = SequenceMatcher(None, gt, ocr)
    distance = len(gt) + len(ocr) - 2 * sum(m.size for m in matcher.get_matching_blocks())
    
    # CER = edit_distance / total_characters
    cer = distance / max(len(gt), 1)
    return min(cer, 1.0)

def calculate_word_accuracy(ground_truth, ocr_output):
    """Calculate word-level accuracy"""
    gt_words = set(ground_truth.lower().split())
    ocr_words = set(ocr_output.lower().split())
    
    if not gt_words:
        return 0.0
    
    correct = len(gt_words.intersection(ocr_words))
    total = len(gt_words)
    
    return correct / total

def extract_fields(text):
    """Extract key fields using regex"""
    fields = {}
    
    # Extract name (pattern for passport format)
    name_pattern = r"(?:Surname|Name)[:\s]*([A-Z][A-Z\s]+)"
    match = re.search(name_pattern, text, re.IGNORECASE)
    if match:
        fields['name'] = match.group(1).strip()
    
    # Extract date of birth
    dob_pattern = r"(?:Date of Birth|DOB)[:\s]*(\d{1,2}[\s/.-]\w{3,9}[\s/.-]\d{4})"
    match = re.search(dob_pattern, text, re.IGNORECASE)
    if match:
        fields['dob'] = match.group(1).strip()
    
    # Extract document number
    doc_pattern = r"(?:Passport No|Document No)[:\s]*([A-Z0-9]{6,12})"
    match = re.search(doc_pattern, text, re.IGNORECASE)
    if match:
        fields['document_number'] = match.group(1).strip()
    
    return fields

def calculate_field_accuracy(ground_truth_fields, ocr_fields):
    """Calculate accuracy of field extraction"""
    total_fields = len(ground_truth_fields)
    if total_fields == 0:
        return 0.0
    
    correct = 0
    for key, value in ground_truth_fields.items():
        if key in ocr_fields:
            # Fuzzy match for field values
            matcher = SequenceMatcher(None, value.lower(), ocr_fields[key].lower())
            if matcher.ratio() > 0.8:  # 80% similarity threshold
                correct += 1
    
    return correct / total_fields

def main():
    if len(sys.argv) != 3:
        print("Usage: python calculate_metrics.py <ground_truth_file> <ocr_output_file>")
        sys.exit(1)
    
    # Read files
    with open(sys.argv[1], 'r', encoding='utf-8') as f:
        ground_truth = f.read()
    
    with open(sys.argv[2], 'r', encoding='utf-8') as f:
        ocr_output = f.read()
    
    # Try to parse ground truth as JSON for structured data
    try:
        gt_data = json.loads(ground_truth)
        gt_text = gt_data.get('full_text', ground_truth)
        gt_fields = {k: v for k, v in gt_data.items() if k != 'full_text'}
    except:
        gt_text = ground_truth
        gt_fields = extract_fields(ground_truth)
    
    # Extract fields from OCR output
    ocr_fields = extract_fields(ocr_output)
    
    # Calculate metrics
    cer = calculate_cer(gt_text, ocr_output)
    word_acc = calculate_word_accuracy(gt_text, ocr_output)
    field_acc = calculate_field_accuracy(gt_fields, ocr_fields)
    
    # Output as CSV line
    print(f"{cer:.4f},{word_acc:.4f},{field_acc:.4f}")

if __name__ == "__main__":
    main()
```

## Running Benchmarks

### 1. Prepare Environment
```bash
# Install Tesseract
sudo apt-get install tesseract-ocr tesseract-ocr-eng

# Install ImageMagick
sudo apt-get install imagemagick

# Install Python dependencies
pip install python-Levenshtein  # Optional for faster CER calculation
```

### 2. Run Full Benchmark
```bash
cd benchmarks
chmod +x run_benchmark.sh
./run_benchmark.sh
```

### 3. Analyze Results
```bash
# View results
cat results.csv

# Generate summary statistics
python analyze_results.py results.csv
```

## Metrics Explanation

### Character Error Rate (CER)
- **Formula**: `CER = (Insertions + Deletions + Substitutions) / Total Characters`
- **Range**: 0.0 (perfect) to 1.0 (completely wrong)
- **Good threshold**: < 0.05 for high-quality documents

### Word Accuracy
- **Formula**: `Correct Words / Total Words`
- **Range**: 0.0 to 1.0
- **Good threshold**: > 0.90 for readable documents

### Field Extraction Accuracy
- **Formula**: `Correctly Extracted Fields / Total Fields`
- **Range**: 0.0 to 1.0
- **Good threshold**: > 0.85 for structured documents

## Performance Optimization Tips

1. **Image Quality**: Ensure minimum 300 DPI
2. **Preprocessing Order**: Resize → Deskew → Denoise → Binarize
3. **Language Models**: Use appropriate language packs
4. **PSM Selection**: Test different PSM modes for your document type
5. **Confidence Scores**: Use Tesseract's confidence scores to filter results

## Sample Results Format

The `results.csv` file will contain:
```csv
image,preprocessing,cer,word_accuracy,field_accuracy,time_ms
passport_001,none,0.0234,0.912,0.667,1250
passport_001,deskew,0.0187,0.934,0.833,1450
passport_001,binarize,0.0156,0.945,1.000,1320
passport_001,combined,0.0098,0.967,1.000,2100
```

## Troubleshooting

### Common Issues
1. **High CER**: Check image quality, try different preprocessing
2. **Field extraction failures**: Adjust regex patterns for document format
3. **Slow processing**: Reduce image size, use parallel processing
4. **Memory issues**: Process images in batches

### Debug Mode
Run with verbose output:
```bash
tesseract input.jpg stdout -l eng --oem 1 --psm 6 -c tessedit_write_images=1
```

This will save intermediate processing steps for debugging.
