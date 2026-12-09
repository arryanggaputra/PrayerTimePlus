import SwiftUI

struct SurahListView: View {
    @ObservedObject var viewModel: QuranViewModel
    let onSurahClick: (SurahMetadata) -> Void
    let onOpenSettings: () -> Void
    let onOpenBookmarks: () -> Void
    
    @State private var searchQuery: String = ""
    @State private var searchBarOffset: CGFloat = 0
    @State private var lastOffset: CGFloat = 0
    
    private let searchBarHeight: CGFloat = 80
    
    var filteredSurahs: [SurahMetadata] {
        if searchQuery.isEmpty {
            return viewModel.surahList
        } else {
            return viewModel.surahList.filter {
                $0.name.localizedCaseInsensitiveContains(searchQuery) ||
                $0.meaning.localizedCaseInsensitiveContains(searchQuery)
            }
        }
    }
    
    var body: some View {
        VStack(spacing: 0) {
            // Custom Header
            QuranHeader(
                title: "Al-Quran",
                actions: {
                    HStack {
                        Button(action: onOpenBookmarks) {
                            Image(systemName: "book.fill")
                                .foregroundColor(.white)
                        }
                        Button(action: onOpenSettings) {
                            Image(systemName: "settings")
                                .foregroundColor(.white)
                        }
                    }
                }
            )
            
            ZStack(alignment: .top) {
                // Surah List
                ScrollView {
                    VStack(spacing: 8) {
                        Spacer().frame(height: searchBarHeight + 20) // Padding for search bar
                        
                        ForEach(filteredSurahs) { surah in
                            SurahListItem(
                                metadata: surah,
                                onClick: { onSurahClick(surah) },
                                isSelected: false
                            )
                        }
                    }
                    .padding(.horizontal)
                    .background(GeometryReader { geo in
                        Color.clear.preference(key: ScrollOffsetPreferenceKey.self, value: geo.frame(in: .named("scroll")).minY)
                    })
                }
                .coordinateSpace(name: "scroll")
                .onPreferenceChange(ScrollOffsetPreferenceKey.self) { value in
                    let delta = value - lastOffset
                    
                    // Sliding logic: hide on scroll down, show on scroll up
                    // Adjust sensitivity with a small threshold
                    if abs(delta) > 0.5 {
                        let newOffset = searchBarOffset + delta
                        withAnimation(.interactiveSpring()) {
                            if value > -20 {
                                searchBarOffset = 0 // sticky top
                            } else {
                                searchBarOffset = min(0, max(-searchBarHeight - 40, newOffset))
                            }
                        }
                    }
                    lastOffset = value
                }
                
                // Sliding Search Bar
                VStack {
                    HStack {
                        Image(systemName: "magnifyingglass")
                            .foregroundColor(.gray)
                        
                        TextField("Search Surah or Meaning...", text: $searchQuery)
                            .textFieldStyle(PlainTextFieldStyle())
                        
                        if !searchQuery.isEmpty {
                            Button(action: { searchQuery = "" }) {
                                Image(systemName: "xmark.circle.fill")
                                    .foregroundColor(.gray)
                            }
                        }
                    }
                    .padding()
                    .background(Color.white)
                    .cornerRadius(12)
                    .shadow(color: Color.black.opacity(0.1), radius: 4, x: 0, y: 2)
                    .padding()
                }
                .offset(y: searchBarOffset)
                .zIndex(1)
            }
        }
        .background(Color.offWhite.edgesIgnoringSafeArea(.all))
    }
}

struct ScrollOffsetPreferenceKey: PreferenceKey {
    static var defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = nextValue()
    }
}
