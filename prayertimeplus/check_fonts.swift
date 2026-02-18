import UIKit

print("Checking registered fonts...")
for family in UIFont.familyNames.sorted() {
    let names = UIFont.fontNames(forFamilyName: family)
    print("Family: \(family) Fonts: \(names)")
}
