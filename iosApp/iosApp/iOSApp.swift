import SwiftUI
import ComposeApp
import GoogleSignIn

@main
struct iOSApp: App {
    init() {
        KoinModulesKt.doInitKoin()
        GoogleSignInSetup.register()
    }
    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    GIDSignIn.sharedInstance.handle(url)
                }
        }
    }
}

/// Connects the GoogleSignIn SDK to the Compose login screen. Does nothing (the button stays hidden)
/// until GOOGLE_IOS_CLIENT_ID is set in Configuration/Config.xcconfig.
enum GoogleSignInSetup {
    static func register() {
        let info = Bundle.main.infoDictionary
        guard let clientId = info?["GIDClientID"] as? String, !clientId.isEmpty else { return }
        let serverId = (info?["GIDServerClientID"] as? String).flatMap { $0.isEmpty ? nil : $0 }
        GoogleSignInRegistrationKt.registerGoogleSignIn(handler: GoogleSignInStarter(clientId: clientId, serverClientId: serverId))
    }
}

final class GoogleSignInStarter: GoogleSignInHandler {
    private let clientId: String
    private let serverClientId: String?

    init(clientId: String, serverClientId: String?) {
        self.clientId = clientId
        self.serverClientId = serverClientId
    }

    func signIn(callback: GoogleSignInCallback) {
        DispatchQueue.main.async {
            guard let presenter = Self.topViewController() else {
                callback.onResult(idToken: nil, error: "No window to present Google sign-in")
                return
            }
            GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: self.clientId, serverClientID: self.serverClientId)
            GIDSignIn.sharedInstance.signIn(withPresenting: presenter) { result, error in
                if let error = error as NSError? {
                    // a closed chooser is not an error for the user
                    let cancelled = error.domain == kGIDSignInErrorDomain && error.code == GIDSignInError.canceled.rawValue
                    callback.onResult(idToken: nil, error: cancelled ? nil : error.localizedDescription)
                } else if let token = result?.user.idToken?.tokenString {
                    callback.onResult(idToken: token, error: nil)
                } else {
                    callback.onResult(idToken: nil, error: "Google did not return an ID token")
                }
            }
        }
    }

    private static func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var top = scene?.windows.first(where: { $0.isKeyWindow })?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}
