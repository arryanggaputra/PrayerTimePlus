import SwiftUI
import CoreLocation

struct ManualLocationView: View {
    @Environment(\.presentationMode) var presentationMode
    @ObservedObject var viewModel: PrayerViewModel
    
    @State private var searchText = ""
    @State private var searchResults: [CLPlacemark] = []
    @State private var isSearching = false
    @State private var errorMessage: String?
    
    var body: some View {
        NavigationView {
            VStack {
                // Search Bar
                HStack {
                    Image(systemName: "magnifyingglass")
                        .foregroundColor(.gray)
                    
                    TextField("Search city (e.g. Jakarta, London)", text: $searchText, onCommit: {
                        performSearch()
                    })
                    .textFieldStyle(RoundedBorderTextFieldStyle())
                    
                    if !searchText.isEmpty {
                        Button(action: {
                            searchText = ""
                            searchResults = []
                        }) {
                            Image(systemName: "xmark.circle.fill")
                                .foregroundColor(.gray)
                        }
                    }
                }
                .padding()
                
                if searchText.isEmpty && searchResults.isEmpty {
                    Text("Type the city name and press search")
                        .font(.caption)
                        .foregroundColor(.gray)
                        .padding(.top, -8)
                }
                
                if isSearching {
                    ProgressView()
                        .padding()
                } else if let error = errorMessage {
                    Text(error)
                        .foregroundColor(.red)
                        .padding()
                }
                
                List(searchResults, id: \.self) { placemark in
                    Button(action: {
                        selectLocation(placemark)
                    }) {
                        VStack(alignment: .leading) {
                            Text(placemark.locality ?? placemark.name ?? "Unknown City")
                                .font(.headline)
                            
                            Text([placemark.administrativeArea, placemark.country].compactMap { $0 }.joined(separator: ", "))
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    }
                }
                
                Spacer()
            }
            .navigationTitle("Select Location")
            .navigationBarItems(trailing: Button("Cancel") {
                presentationMode.wrappedValue.dismiss()
            })
        }
    }
    
    private func performSearch() {
        guard !searchText.isEmpty else { return }
        
        isSearching = true
        errorMessage = nil
        
        let geocoder = CLGeocoder()
        geocoder.geocodeAddressString(searchText) { placemarks, error in
            DispatchQueue.main.async {
                self.isSearching = false
                if let error = error {
                    self.errorMessage = "Location not found. Please try again."
                    print("Geocoding error: \(error.localizedDescription)")
                    return
                }
                
                self.searchResults = placemarks ?? []
            }
        }
    }
    
    private func selectLocation(_ placemark: CLPlacemark) {
        guard let location = placemark.location else { return }
        
        let city = placemark.locality ?? placemark.subAdministrativeArea ?? placemark.name ?? "Unknown"
        let country = placemark.country ?? ""
        let timeZoneId = placemark.timeZone?.identifier ?? "UTC"
        
        viewModel.setManualLocation(
            latitude: location.coordinate.latitude,
            longitude: location.coordinate.longitude,
            city: city,
            country: country,
            timeZoneIdentifier: timeZoneId
        )
        
        presentationMode.wrappedValue.dismiss()
    }
}
