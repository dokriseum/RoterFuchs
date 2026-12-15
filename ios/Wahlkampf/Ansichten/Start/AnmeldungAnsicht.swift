import AuthenticationServices
import SwiftUI

struct AnmeldungAnsicht: View {
    let ohneKonto: () -> Void
    @Environment(AppModell.self) private var m
    @Environment(\.webAuthenticationSession) private var browser
    @Environment(\.openURL) private var oeffnen
    @State private var fehler: String?
    @State private var laeuft = false

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 48)
            Image(systemName: "mappin.and.ellipse")
                .font(.system(size: 34, weight: .semibold))
                .foregroundStyle(.white)
                .frame(width: 72, height: 72)
                .background(.rot, in: RoundedRectangle(cornerRadius: 16))
                .accessibilityHidden(true)
            Text("Wahlkampf-App")
                .font(.largeTitle.bold())
                .padding(.top, 24)
            Text("Aktionen, Plakate, Haustür und Infostände an einem Ort.")
                .font(.body)
                .foregroundStyle(.secondary)
                .padding(.top, 8)
            Spacer()
            if let fehler {
                Text(fehler).font(.subheadline).foregroundStyle(.rot).padding(.bottom, 12)
            }
            VStack(spacing: 12) {
                HauptKnopf("Mit Mitgliedernetz anmelden", laedt: laeuft) { starten(passkey: false) }
                Button { starten(passkey: true) } label: {
                    Label("Mit Passkey anmelden", systemImage: "person.badge.key").frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .tint(.primary)
                .disabled(laeuft)
                Button("Ohne Konto mitmachen", action: ohneKonto)
                    .font(.body.weight(.semibold))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 6)
                if let demo = m.demo { demo.anmeldebereich(ohneKonto: ohneKonto) }
            }
            Label("Kein Tracking. Standort nur, solange die App offen ist.", systemImage: "checkmark.shield")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .padding(.top, 24)
            Button {
                if let u = URL(string: UIApplication.openSettingsURLString) { oeffnen(u) }
            } label: {
                Label("Deutsch · English", systemImage: "globe").font(.footnote)
            }
            .tint(.secondary)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 16)
        }
        .padding(.horizontal, 24)
        .background(Color(.systemGroupedBackground))
        .toolbar(.hidden, for: .navigationBar)
    }

    private func starten(passkey: Bool) {
        fehler = nil
        laeuft = true
        Task {
            defer { laeuft = false }
            let url: URL
            do {
                url = try await m.anmeldung.url(passkey: passkey)
            } catch {
                fehler = String(localized: "Server nicht erreichbar")
                return
            }
            do {
                let rueck = try await browser.authenticate(using: url, callbackURLScheme: Oidc.schema, preferredBrowserSession: .ephemeral)
                try await m.anmeldung.abschliessen(rueck)
            } catch let e as ASWebAuthenticationSessionError where e.code == .canceledLogin {
                // selbst abgebrochen, kein Fehler
            } catch {
                fehler = String(localized: "Anmeldung hat nicht geklappt. \(error.localizedDescription)")
            }
        }
    }
}
