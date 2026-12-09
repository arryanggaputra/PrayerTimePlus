import SwiftUI
import WebKit

struct SVGView: UIViewRepresentable {
    let svgName: String
    
    func makeUIView(context: Context) -> WKWebView {
        let webView = WKWebView()
        webView.backgroundColor = .clear
        webView.isOpaque = false
        webView.scrollView.isScrollEnabled = false
        return webView
    }
    
    func updateUIView(_ uiView: WKWebView, context: Context) {
        if let url = Bundle.main.url(forResource: svgName, withExtension: "svg") {
            uiView.loadFileURL(url, allowingReadAccessTo: url.deletingLastPathComponent())
        }
    }
}

struct QuranDetailView: View {
    let surahNumber: Int
    let surahName: String
    @ObservedObject var viewModel: QuranViewModel
    let onBack: () -> Void
    let onOpenSettings: () -> Void
    
    @State private var lastAyaLoaded: Int = 20
    @State private var showBottomSheet = false
    @State private var selectedVerse: (Int, [VerseText])? = nil
    
    var body: some View {
        VStack(spacing: 0) {
            // Header
            QuranHeader(
                title: surahName,
                onBack: onBack,
                titleContent: {
                    AnyView(
                        HStack {
                            Text("\(surahNumber). \(surahName)")
                                .font(.system(size: 18, weight: .bold))
                                .foregroundColor(.white)
                            
                            Spacer().frame(width: 8)
                            
                            let surahFontId = String(format: "surah%03d", surahNumber)
                            Text(surahFontId)
                                .font(.custom("SurahNamesV4", size: 24))
                                .foregroundColor(.white.opacity(0.9))
                        }
                    )
                },
                actions: {
                    Button(action: onOpenSettings) {
                        Image(systemName: "settings")
                            .foregroundColor(.white)
                    }
                }
            )
            
            if viewModel.isLoading && viewModel.currentVersesMap.isEmpty {
                Spacer()
                ProgressView("Loading...")
                Spacer()
            } else if let error = viewModel.errorMessage {
                Spacer()
                Text(error)
                    .foregroundColor(.red)
                    .padding()
                Button("Retry") {
                    viewModel.loadSurah(surahNumber, toAya: lastAyaLoaded)
                }
                Spacer()
            } else {
                ScrollViewReader { proxy in
                    List {
                        // Bismillah
                        if surahNumber != 9 {
                            Section {
                                HStack {
                                    Spacer()
                                    SVGView(svgName: "bismillah")
                                        .frame(width: 200, height: 60)
                                    Spacer()
                                }
                                .listRowBackground(Color.clear)
                                .listRowSeparator(.hidden)
                            }
                        }
                        
                        let ayaNumbers = viewModel.currentVersesMap.keys.sorted()
                        ForEach(ayaNumbers, id: \.self) { aya in
                            let verses = viewModel.currentVersesMap[aya] ?? []
                            
                            VerseRow(
                                aya: aya,
                                verses: verses,
                                viewModel: viewModel,
                                onAction: {
                                    selectedVerse = (aya, verses)
                                    showBottomSheet = true
                                }
                            )
                            .id(aya)
                            .onAppear {
                                if aya == ayaNumbers.last && !viewModel.isLoading {
                                    lastAyaLoaded += 20
                                    viewModel.loadSurah(surahNumber, toAya: lastAyaLoaded)
                                }
                            }
                        }
                    }
                    .listStyle(PlainListStyle())
                }
            }
        }
        .background(Color.white.edgesIgnoringSafeArea(.all))
        .onAppear {
            viewModel.loadSurah(surahNumber, toAya: lastAyaLoaded)
        }
        .sheet(isPresented: $showBottomSheet) {
            if let selected = selectedVerse {
                if #available(iOS 16.0, *) {
                    VerseActionBottomSheet(
                        surahNumber: surahNumber,
                        surahName: surahName,
                        ayaNumber: selected.0,
                        verses: selected.1,
                        viewModel: viewModel,
                        onDismiss: { showBottomSheet = false }
                    )
                    .presentationDetents([.medium, .large])
                } else {
                    VerseActionBottomSheet(
                        surahNumber: surahNumber,
                        surahName: surahName,
                        ayaNumber: selected.0,
                        verses: selected.1,
                        viewModel: viewModel,
                        onDismiss: { showBottomSheet = false }
                    )
                }
            }
        }
    }
}
