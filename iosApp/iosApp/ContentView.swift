import RecipeComposeShared
import SwiftUI
import UIKit

/// Hosts the shared Kotlin controller. Compose owns its screen state.
///
/// - Author: Stefan Bayne
/// - Since: 2026-08-22
private struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(
        _ uiViewController: UIViewController,
        context: Context
    ) {
    }
}

/// Gives Compose the full window so it applies the safe area once.
struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}
