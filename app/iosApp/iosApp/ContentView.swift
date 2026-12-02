import Shared
import SwiftUI
import UIKit

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        let controller = MainViewControllerKt.MainViewController()
        controller.view.backgroundColor = .clear
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ZStack {
            LinearGradient(
                colors: [
                    Color(red: 0.918, green: 0.945, blue: 0.980),
                    Color(red: 0.875, green: 0.935, blue: 0.992),
                    Color(red: 0.922, green: 0.960, blue: 0.985)
                ],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .ignoresSafeArea()

            ComposeView()
                .ignoresSafeArea()
        }
        .preferredColorScheme(.light)
    }
}
