import SwiftUI
import StoreKit
import Combine

/// Consumable "tip the developer" purchases. Tips unlock nothing; they only say thanks.
/// Product IDs must match the consumable in-app purchases set up in App Store Connect.
enum TipProduct {
    static let ids = ["tip_small", "tip_medium", "tip_large"]

    static func title(for id: String) -> String {
        switch id {
        case "tip_small": return "Small Tip"
        case "tip_medium": return "Medium Tip"
        case "tip_large": return "Large Tip"
        default: return "Tip"
        }
    }
}

@MainActor
final class TipJarStore: ObservableObject {
    static let shared = TipJarStore()

    enum LoadState { case loading, loaded, failed }

    @Published private(set) var products: [Product] = []
    @Published private(set) var loadState: LoadState = .loading
    @Published private(set) var purchasingID: String?
    @Published var thankYouShown = false
    @Published var errorMessage: String?

    private var updatesTask: Task<Void, Never>?

    private init() {}

    /// Call once at launch so transactions that finish outside the app
    /// (Ask to Buy, interrupted purchases) are still finished.
    func startObservingTransactions() {
        guard updatesTask == nil else { return }
        updatesTask = Task {
            for await result in Transaction.updates {
                if case .verified(let transaction) = result {
                    await transaction.finish()
                }
            }
        }
    }

    func loadProducts() async {
        if !products.isEmpty { return }
        loadState = .loading
        do {
            let fetched = try await Product.products(for: TipProduct.ids)
            products = fetched.sorted { $0.price < $1.price }
            loadState = products.isEmpty ? .failed : .loaded
        } catch {
            loadState = .failed
        }
    }

    func purchase(_ product: Product) async {
        purchasingID = product.id
        defer { purchasingID = nil }
        do {
            let result = try await product.purchase()
            switch result {
            case .success(let verification):
                if case .verified(let transaction) = verification {
                    await transaction.finish()
                    thankYouShown = true
                } else {
                    errorMessage = "The purchase could not be verified."
                }
            case .pending, .userCancelled:
                break
            @unknown default:
                break
            }
        } catch {
            errorMessage = "The purchase could not be completed. Please try again."
        }
    }
}

struct TipJarView: View {
    @ObservedObject private var store = TipJarStore.shared
    @Environment(\.presentationMode) private var presentationMode

    var body: some View {
        ZStack {
            Color.offWhite.edgesIgnoringSafeArea(.all)

            VStack(spacing: 0) {
                ZStack {
                    LinearGradient(
                        gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                    HStack {
                        Button(action: { presentationMode.wrappedValue.dismiss() }) {
                            Image(systemName: "chevron.left")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                        }
                        .padding(.leading, 20)

                        Spacer()

                        Text("Support the App")
                            .font(.headline)
                            .foregroundColor(.white)

                        Spacer()

                        Color.clear
                            .frame(width: 44)
                            .padding(.trailing, 20)
                    }
                    .padding(.top, 50)
                    .padding(.bottom, 10)
                }
                .frame(height: 100)

                ScrollView {
                    VStack(spacing: 16) {
                        Image(systemName: "heart.fill")
                            .font(.system(size: 44))
                            .foregroundColor(.goldAccent)
                            .padding(.top, 8)

                        Text("Prayer Time Plus is free, with no ads and no tracking. If it helps you, a tip keeps it that way.")
                            .font(.subheadline)
                            .foregroundColor(.gray)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal, 8)

                        tipList

                        Text("Tips are optional and unlock no extra features.")
                            .font(.caption)
                            .foregroundColor(.gray)
                            .multilineTextAlignment(.center)
                    }
                    .padding(20)
                }
            }
            .edgesIgnoringSafeArea(.top)
        }
        .navigationBarHidden(true)
        .task { await store.loadProducts() }
        .alert("Thank you!", isPresented: $store.thankYouShown) {
            Button("OK", role: .cancel) {}
        } message: {
            Text("JazakAllahu khairan for supporting Prayer Time Plus.")
        }
        .alert("Purchase Failed", isPresented: Binding(
            get: { store.errorMessage != nil },
            set: { if !$0 { store.errorMessage = nil } }
        )) {
            Button("OK", role: .cancel) {}
        } message: {
            Text(store.errorMessage ?? "")
        }
    }

    @ViewBuilder
    private var tipList: some View {
        switch store.loadState {
        case .loading:
            ProgressView().padding(24)
        case .failed:
            VStack(spacing: 12) {
                Text("Tips are not available right now.")
                    .font(.subheadline)
                    .foregroundColor(.gray)
                Button("Try Again") {
                    Task { await store.loadProducts() }
                }
                .foregroundColor(.greenPrimary)
            }
            .padding(24)
        case .loaded:
            ForEach(store.products, id: \.id) { product in
                TipRow(
                    title: TipProduct.title(for: product.id),
                    price: product.displayPrice,
                    isPurchasing: store.purchasingID == product.id,
                    isDisabled: store.purchasingID != nil
                ) {
                    Task { await store.purchase(product) }
                }
            }
        }
    }
}

private struct TipRow: View {
    let title: String
    let price: String
    let isPurchasing: Bool
    let isDisabled: Bool
    let action: () -> Void

    var body: some View {
        HStack(spacing: 16) {
            Image(systemName: "gift.fill")
                .font(.system(size: 20))
                .foregroundColor(.greenPrimary)
                .frame(width: 32, height: 32)

            Text(title)
                .font(.system(size: 16, weight: .medium))
                .foregroundColor(.primary)

            Spacer()

            Button(action: action) {
                if isPurchasing {
                    ProgressView().tint(.white)
                        .frame(minWidth: 64)
                } else {
                    Text(price)
                        .font(.system(size: 15, weight: .semibold))
                        .frame(minWidth: 64)
                }
            }
            .padding(.vertical, 8)
            .padding(.horizontal, 14)
            .background(Color.greenPrimary)
            .foregroundColor(.white)
            .cornerRadius(10)
            .disabled(isDisabled)
        }
        .padding(16)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}
