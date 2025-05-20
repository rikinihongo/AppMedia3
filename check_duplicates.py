def check_duplicates_using_set(string_list):
    """
    Check for duplicate strings using a set.
    Returns: List of duplicate strings
    """
    seen = set()
    duplicates = set()
    
    for item in string_list:
        if item in seen:
            duplicates.add(item)
        else:
            seen.add(item)
    
    return list(duplicates)

def check_duplicates_in_string(text):
    """
    Check for duplicate characters in a string.
    Returns: List of duplicate characters
    """
    char_count = {}
    
    for char in text:
        char_count[char] = char_count.get(char, 0) + 1
    
    return [char for char, count in char_count.items() if count > 1]

def main():
    # Example 1: Check duplicate strings in a list
    string_list = ["apple", "banana", "apple", "cherry", "date", "banana", "elderberry"]
    duplicates = check_duplicates_using_set(string_list)
    print("Duplicate strings in list:", duplicates)
    
    # Example 2: Check duplicate characters in a string
    text = "programming"
    duplicate_chars = check_duplicates_in_string(text)
    print("Duplicate characters in string:", duplicate_chars)

if __name__ == "__main__":
    main() 