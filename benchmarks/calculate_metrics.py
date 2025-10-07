#!/usr/bin/env python3
"""
OCR Metrics Calculator
Calculates CER (Character Error Rate), Word Accuracy, and Field Extraction Accuracy
"""

import sys
import json
import re
from difflib import SequenceMatcher

def levenshtein_distance(s1, s2):
    """Calculate the Levenshtein distance between two strings"""
    if len(s1) < len(s2):
        return levenshtein_distance(s2, s1)
    
    if len(s2) == 0:
        return len(s1)
    
    previous_row = range(len(s2) + 1)
    for i, c1 in enumerate(s1):
        current_row = [i + 1]
        for j, c2 in enumerate(s2):
            # j+1 instead of j since previous_row and current_row are one character longer
            insertions = previous_row[j + 1] + 1
            deletions = current_row[j] + 1
            substitutions = previous_row[j] + (c1 != c2)
            current_row.append(min(insertions, deletions, substitutions))
        previous_row = current_row
    
    return previous_row[-1]

def calculate_cer(ground_truth, ocr_output):
    """
    Calculate Character Error Rate (CER)
    CER = (insertions + deletions + substitutions) / length(ground_truth)
    """
    # Normalize text - remove extra whitespace but preserve structure
    gt = ' '.join(ground_truth.split())
    ocr = ' '.join(ocr_output.split())
    
    if len(gt) == 0:
        return 1.0 if len(ocr) > 0 else 0.0
    
    # Calculate edit distance
    distance = levenshtein_distance(gt, ocr)
    
    # CER = edit_distance / ground_truth_length
    cer = distance / len(gt)
    
    # Cap at 1.0 (100% error rate)
    return min(cer, 1.0)

def calculate_word_accuracy(ground_truth, ocr_output):
    """
    Calculate word-level accuracy
    Accuracy = correctly recognized words / total words
    """
    # Tokenize into words (alphanumeric sequences)
    gt_words = re.findall(r'\b\w+\b', ground_truth.lower())
    ocr_words = re.findall(r'\b\w+\b', ocr_output.lower())
    
    if len(gt_words) == 0:
        return 0.0
    
    # Count matching words (considering position)
    matches = 0
    ocr_word_set = set(ocr_words)
    
    for word in gt_words:
        if word in ocr_word_set:
            matches += 1
            ocr_word_set.remove(word)  # Remove to avoid double counting
    
    return matches / len(gt_words)

def extract_document_fields(text):
    """
    Extract key fields from document text using regex patterns
    Returns a dictionary of extracted fields
    """
    fields = {}
    
    # Name extraction patterns
    name_patterns = [
        r"(?:Name|Surname|Last Name|Family Name)[:\s]*([A-Z][A-Za-z\s]+?)(?:\n|$)",
        r"(?:Given Names?|First Names?)[:\s]*([A-Z][A-Za-z\s]+?)(?:\n|$)",
        r"^([A-Z][A-Z\s]+)$",  # All caps name on its own line
    ]
    
    for pattern in name_patterns:
        matches = re.findall(pattern, text, re.MULTILINE | re.IGNORECASE)
        if matches:
            # Combine multiple name parts
            full_name = ' '.join(matches).strip()
            if full_name:
                fields['name'] = full_name
                break
    
    # Date of Birth extraction patterns
    dob_patterns = [
        r"(?:Date of Birth|DOB|Birth Date)[:\s]*(\d{1,2}[\s/\-\.]\w{3,9}[\s/\-\.]\d{2,4})",
        r"(?:Born)[:\s]*(\d{1,2}[\s/\-\.]\w{3,9}[\s/\-\.]\d{2,4})",
        r"(\d{1,2}[\s/\-\.]\d{1,2}[\s/\-\.]\d{4})",  # Numeric date format
    ]
    
    for pattern in dob_patterns:
        match = re.search(pattern, text, re.IGNORECASE)
        if match:
            fields['dob'] = match.group(1).strip()
            break
    
    # Document Number extraction patterns
    doc_patterns = [
        r"(?:Passport No|Document No|Number|ID)[:\s]*([A-Z0-9]{6,15})",
        r"(?:No\.)[:\s]*([A-Z0-9]{6,15})",
        r"([A-Z]{1,3}[0-9]{6,12})",  # Common passport format
    ]
    
    for pattern in doc_patterns:
        match = re.search(pattern, text, re.IGNORECASE)
        if match:
            fields['document_number'] = match.group(1).strip()
            break
    
    # MRZ (Machine Readable Zone) extraction for passports
    mrz_pattern = r"P<[A-Z]{3}([A-Z]+)<<([A-Z<]+)"
    mrz_match = re.search(mrz_pattern, text)
    if mrz_match:
        surname = mrz_match.group(1).replace('<', ' ').strip()
        given_names = mrz_match.group(2).replace('<', ' ').strip()
        if 'name' not in fields:
            fields['name'] = f"{given_names} {surname}"
    
    return fields

def calculate_field_accuracy(ground_truth_fields, ocr_fields):
    """
    Calculate accuracy of field extraction
    Uses fuzzy matching for field comparison
    """
    if not ground_truth_fields:
        return 1.0 if not ocr_fields else 0.0
    
    total_score = 0
    field_count = 0
    
    for field_name, gt_value in ground_truth_fields.items():
        field_count += 1
        
        if field_name in ocr_fields:
            ocr_value = ocr_fields[field_name]
            
            # Normalize for comparison
            gt_norm = gt_value.lower().strip()
            ocr_norm = ocr_value.lower().strip()
            
            # Calculate similarity using sequence matcher
            matcher = SequenceMatcher(None, gt_norm, ocr_norm)
            similarity = matcher.ratio()
            
            # Consider it correct if similarity > 80%
            if similarity > 0.8:
                total_score += 1.0
            else:
                # Partial credit based on similarity
                total_score += similarity
    
    return total_score / field_count if field_count > 0 else 0.0

def parse_ground_truth(file_content):
    """
    Parse ground truth file which can be either:
    1. Plain text
    2. JSON with structured fields
    """
    try:
        # Try to parse as JSON
        data = json.loads(file_content)
        if isinstance(data, dict):
            full_text = data.get('full_text', '')
            fields = {k: v for k, v in data.items() if k != 'full_text'}
            return full_text, fields
    except (json.JSONDecodeError, ValueError):
        pass
    
    # Fall back to plain text and extract fields
    return file_content, extract_document_fields(file_content)

def main():
    """Main function to calculate OCR metrics"""
    if len(sys.argv) != 3:
        print("Usage: python calculate_metrics.py <ground_truth_file> <ocr_output_file>")
        print("Output format: CER,word_accuracy,field_accuracy")
        sys.exit(1)
    
    ground_truth_file = sys.argv[1]
    ocr_output_file = sys.argv[2]
    
    try:
        # Read ground truth
        with open(ground_truth_file, 'r', encoding='utf-8', errors='ignore') as f:
            ground_truth_content = f.read()
        
        # Read OCR output
        with open(ocr_output_file, 'r', encoding='utf-8', errors='ignore') as f:
            ocr_output = f.read()
        
        # Parse ground truth
        gt_text, gt_fields = parse_ground_truth(ground_truth_content)
        
        # If no full text in ground truth, use the raw content
        if not gt_text:
            gt_text = ground_truth_content
        
        # Extract fields from OCR output
        ocr_fields = extract_document_fields(ocr_output)
        
        # Calculate metrics
        cer = calculate_cer(gt_text, ocr_output)
        word_accuracy = calculate_word_accuracy(gt_text, ocr_output)
        field_accuracy = calculate_field_accuracy(gt_fields, ocr_fields)
        
        # Output as CSV line (no headers)
        print(f"{cer:.4f},{word_accuracy:.4f},{field_accuracy:.4f}")
        
    except FileNotFoundError as e:
        print(f"Error: File not found - {e}", file=sys.stderr)
        sys.exit(1)
    except Exception as e:
        print(f"Error: {e}", file=sys.stderr)
        sys.exit(1)

if __name__ == "__main__":
    main()
