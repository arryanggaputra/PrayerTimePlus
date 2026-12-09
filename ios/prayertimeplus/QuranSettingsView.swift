import SwiftUI

struct QuranSettingsSubView: View {
    @ObservedObject var viewModel: QuranViewModel
    let onBack: () -> Void
    
    var body: some View {
        VStack(spacing: 0) {
            QuranHeader(
                title: "Quran Settings",
                onBack: onBack
            )
            
            Form {
                Section(header: Text("Appearance")) {
                    Toggle("Show Translation", isOn: $viewModel.showTranslation)
                        .onChange(of: viewModel.showTranslation) { _ in
                            viewModel.savePreferences()
                        }
                    
                    VStack(alignment: .leading) {
                        Text("Arabic Font Size: \(Int(viewModel.arabicFontSize))")
                        Slider(value: $viewModel.arabicFontSize, in: 20...48, step: 2)
                            .onChange(of: viewModel.arabicFontSize) { _ in
                                viewModel.savePreferences()
                            }
                    }
                    
                    Picker("Arabic Font", selection: $viewModel.arabicFont) {
                        Text("Uthmanic").tag("uthmanic")
                        Text("IndoPak").tag("indopak")
                    }
                    .pickerStyle(SegmentedPickerStyle())
                    .onChange(of: viewModel.arabicFont) { _ in
                        viewModel.savePreferences()
                    }
                }
                
                Section(header: Text("Translations")) {
                    ForEach(viewModel.translations) { trans in
                        HStack {
                            VStack(alignment: .leading) {
                                Text(trans.name)
                                    .font(.subheadline)
                                Text(trans.language)
                                    .font(.caption2)
                                    .foregroundColor(.secondary)
                            }
                            
                            Spacer()
                            
                            if trans.isDownloaded {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundColor(.green)
                            } else if viewModel.downloadingIds.contains(trans.id) {
                                ProgressView()
                            } else {
                                Button(action: {
                                    viewModel.downloadTranslation(trans.id)
                                }) {
                                    Image(systemName: "icloud.and.arrow.down")
                                        .foregroundColor(.blue)
                                }
                            }
                            
                            Toggle("", isOn: Binding(
                                get: { viewModel.selectedTranslationIds.contains(trans.id) },
                                set: { _ in viewModel.toggleTranslation(trans.id) }
                            ))
                            .labelsHidden()
                        }
                    }
                }
                
                Section {
                    Button("Clear Quran Cache", role: .destructive) {
                        viewModel.clearCache()
                    }
                }
            }
        }
        .background(Color.offWhite.edgesIgnoringSafeArea(.all))
    }
}

struct QuranBookmarksView: View {
    @ObservedObject var viewModel: QuranViewModel
    let onBack: () -> Void
    let onBookmarkClick: (Int, Int, String) -> Void
    
    var body: some View {
        VStack(spacing: 0) {
            QuranHeader(
                title: "Bookmarks",
                onBack: onBack
            )
            
            if viewModel.bookmarks.isEmpty {
                Spacer()
                VStack(spacing: 24) {
                    Image(systemName: "bookmark")
                        .font(.system(size: 64))
                        .foregroundColor(Color.greenPrimary.opacity(0.5))
                    
                    Text("The best among you are those who learn the Quran and teach it.")
                        .font(.headline)
                        .italic()
                        .multilineTextAlignment(.center)
                        .foregroundColor(.primary)
                        .padding(.horizontal, 32)
                    
                    Text("Start your journey by adding bookmarks while reading.")
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 32)
                }
                Spacer()
            } else {
                List {
                    ForEach(viewModel.bookmarks, id: \.self) { bookmark in
                        let parts = bookmark.split(separator: ":")
                        if parts.count >= 3 {
                            let surah = Int(parts[0]) ?? 0
                            let aya = Int(parts[1]) ?? 0
                            let name = String(parts[2])
                            
                            Button(action: {
                                onBookmarkClick(surah, aya, name)
                            }) {
                                HStack {
                                    VStack(alignment: .leading) {
                                        Text(name)
                                            .font(.headline)
                                        Text("Surah \(surah), Aya \(aya)")
                                            .font(.caption)
                                            .foregroundColor(.secondary)
                                    }
                                    Spacer()
                                    Image(systemName: "chevron.right")
                                        .foregroundColor(.gray)
                                }
                                .padding(.vertical, 4)
                            }
                        }
                    }
                    .onDelete { indexSet in
                        for index in indexSet {
                            viewModel.bookmarks.remove(at: index)
                        }
                        viewModel.savePreferences()
                    }
                }
                .listStyle(PlainListStyle())
            }
        }
        .background(Color.white.edgesIgnoringSafeArea(.all))
    }
}
