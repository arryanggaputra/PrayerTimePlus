import SwiftUI

enum QuranViewMode {
    case list, detail(Int, String), settings, bookmarks
}

struct QuranScreen: View {
    @StateObject private var viewModel = QuranViewModel()
    @State private var viewMode: QuranViewMode = .list
    @State private var previousViewMode: QuranViewMode = .list
    
    var body: some View {
        ZStack {
            switch viewMode {
            case .list:
                SurahListView(
                    viewModel: viewModel,
                    onSurahClick: { surah in
                        viewMode = .detail(surah.number, surah.name)
                    },
                    onOpenSettings: {
                        previousViewMode = .list
                        viewMode = .settings
                    },
                    onOpenBookmarks: {
                        previousViewMode = .list
                        viewMode = .bookmarks
                    }
                )
                
            case .detail(let number, let name):
                QuranDetailView(
                    surahNumber: number,
                    surahName: name,
                    viewModel: viewModel,
                    onBack: {
                        viewMode = .list
                    },
                    onOpenSettings: {
                        previousViewMode = .detail(number, name)
                        viewMode = .settings
                    }
                )
                
            case .settings:
                QuranSettingsSubView(
                    viewModel: viewModel,
                    onBack: {
                        viewMode = previousViewMode
                    }
                )
                
            case .bookmarks:
                QuranBookmarksView(
                    viewModel: viewModel,
                    onBack: {
                        viewMode = .list
                    },
                    onBookmarkClick: { surah, aya, name in
                        viewMode = .detail(surah, name)
                    }
                )
            }
        }
        .navigationBarHidden(true) // We use custom headers
    }
}
