import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MainViewControllerKt.MainViewController()

        IOSMSALWrapperImplKt.getController = {
            return controller
        }

        IOSScanQrCodeLauncherKt.startScannerControllerFunction = {
            let secondViewController = ScannerViewController()
            controller.present(secondViewController, animated: true, completion: nil)
        }

        IOSAppServicesKt.shareFileFunction = { (fp: String) -> Void in
            let urlString = NSURL.fileURL(withPath: fp).absoluteString
            let url: URL! = URL(string: urlString)
            // let data = try! FileShareModel(url: url, title: url.lastPathComponent)

            let activityController = UIActivityViewController(activityItems: [url], applicationActivities: nil)
            activityController.popoverPresentationController?.sourceView = controller.view
            controller.present(activityController, animated: true, completion: nil)
        }

        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
                .ignoresSafeArea(.keyboard) // Compose has own keyboard handler
    }
}
