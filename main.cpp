#define SFML_STATIC
#include <SFML/Graphics.hpp>
#include <SFML/Network.hpp>
#include <iostream>
#include <vector>
#include <string>
#include <sstream>
#include <cstdlib>
#include <cmath>

int phoneWidth = 1080;
int phoneHeight = 2400;
int winWidth = 360;
int winHeight = 800;

// Runs in background = faster response
void sendTouch(int x, int y) {
    float scaleX = (float)phoneWidth / winWidth;
    float scaleY = (float)phoneHeight / winHeight;
    int px = (int)(x * scaleX);
    int py = (int)(y * scaleY);
    std::string cmd = "start /b adb shell input tap "
        + std::to_string(px) + " "
        + std::to_string(py)
        + " > nul 2>&1";
    system(cmd.c_str());
}

void sendSwipe(int x1, int y1, int x2, int y2) {
    float scaleX = (float)phoneWidth / winWidth;
    float scaleY = (float)phoneHeight / winHeight;
    int px1 = (int)(x1 * scaleX);
    int py1 = (int)(y1 * scaleY);
    int px2 = (int)(x2 * scaleX);
    int py2 = (int)(y2 * scaleY);
    std::string cmd = "start /b adb shell input swipe "
        + std::to_string(px1) + " "
        + std::to_string(py1) + " "
        + std::to_string(px2) + " "
        + std::to_string(py2)
        + " 100 > nul 2>&1";
    system(cmd.c_str());
}

int main(int argc, char* argv[]) {

    // Check for wireless mode argument
    std::string mode = "wired";
    std::string phoneIP = "127.0.0.1";

    for (int i = 1; i < argc; i++) {
        std::string arg = argv[i];
        if (arg == "--wireless" && i + 1 < argc) {
            mode = "wireless";
            phoneIP = argv[i + 1];
        }
    }

    std::cout << "================================" << std::endl;
    std::cout << "   SCREENCAST - USB MIRROR" << std::endl;
    std::cout << "   Mode: " << mode << std::endl;
    std::cout << "================================" << std::endl;
    std::cout << "[!] LEFT CLICK  = tap phone" << std::endl;
    std::cout << "[!] RIGHT CLICK = back button" << std::endl;
    std::cout << "[!] SCROLL      = swipe up/down" << std::endl;
    std::cout << "[!] SPACE       = home button" << std::endl;
    std::cout << "[!] BACKSPACE   = back button" << std::endl;
    std::cout << "[!] R key       = recent apps" << std::endl;
    std::cout << "[!] L key       = landscape" << std::endl;
    std::cout << "[!] P key       = portrait" << std::endl;
    std::cout << "[!] A key       = auto rotate" << std::endl;
    std::cout << "[!] ESC         = quit" << std::endl;
    std::cout << std::endl;

    sf::TcpSocket socket;
    socket.setBlocking(true);

    std::cout << "[*] Connecting to "
              << phoneIP << ":6000..." << std::endl;

    if (socket.connect(phoneIP, 6000) != sf::Socket::Done) {
        std::cerr << "[!] Connection failed!" << std::endl;
        std::cerr << "    Open ScreenCast app and tap START first"
                  << std::endl;
        system("pause");
        return -1;
    }
    std::cout << "[OK] Connected!" << std::endl;

    std::string resLine = "";
    char c;
    std::size_t received;
    for (int i = 0; i < 50; i++) {
        if (socket.receive(&c, 1, received) != sf::Socket::Done) break;
        if (c == '\n') break;
        resLine += c;
    }
    std::cout << "[OK] Resolution: " << resLine << std::endl;

    std::stringstream ss(resLine);
    std::string token;
    if (std::getline(ss, token, ',')) {
        try { phoneWidth = std::stoi(token); } catch (...) {}
    }
    if (std::getline(ss, token)) {
        try { phoneHeight = std::stoi(token); } catch (...) {}
    }

    winHeight = 860;
    winWidth = (int)((float)phoneWidth *
        ((float)winHeight / (float)phoneHeight));

    std::cout << "[OK] Window: "
              << winWidth << "x" << winHeight << std::endl;

    sf::RenderWindow window(
        sf::VideoMode(winWidth, winHeight),
        "ScreenCast - USB Mirror",
        sf::Style::Default
    );
    window.setVerticalSyncEnabled(false);
    window.setFramerateLimit(0);

    sf::Texture texture;
    texture.setSmooth(true);
    sf::Sprite sprite;

    bool mousePressed = false;
    int pressX = 0, pressY = 0;

    std::vector<uint8_t> data;
    data.reserve(500000);

    std::cout << "[OK] Window opened!" << std::endl;
    std::cout << "[!] Click on window to control phone" << std::endl;

    while (window.isOpen()) {
        sf::Event event;
        while (window.pollEvent(event)) {

            if (event.type == sf::Event::Closed)
                window.close();

            if (event.type == sf::Event::KeyPressed) {

                // ESC = quit
                if (event.key.code == sf::Keyboard::Escape)
                    window.close();

                // SPACE = home
                if (event.key.code == sf::Keyboard::Space) {
                    system("start /b adb shell input keyevent 3 > nul 2>&1");
                    std::cout << "[TOUCH] Home" << std::endl;
                }

                // BACKSPACE = back
                if (event.key.code == sf::Keyboard::BackSpace) {
                    system("start /b adb shell input keyevent 4 > nul 2>&1");
                    std::cout << "[TOUCH] Back" << std::endl;
                }

                // R = recent apps
                if (event.key.code == sf::Keyboard::R) {
                    system("start /b adb shell input keyevent 187 > nul 2>&1");
                    std::cout << "[TOUCH] Recent apps" << std::endl;
                }

                // L = force landscape
                if (event.key.code == sf::Keyboard::L) {
                    system("start /b adb shell settings put system accelerometer_rotation 0 > nul 2>&1");
                    system("start /b adb shell settings put system user_rotation 1 > nul 2>&1");
                    std::cout << "[ROTATE] Landscape" << std::endl;
                }

                // P = force portrait
                if (event.key.code == sf::Keyboard::P) {
                    system("start /b adb shell settings put system accelerometer_rotation 0 > nul 2>&1");
                    system("start /b adb shell settings put system user_rotation 0 > nul 2>&1");
                    std::cout << "[ROTATE] Portrait" << std::endl;
                }

                // A = auto rotate on
                if (event.key.code == sf::Keyboard::A) {
                    system("start /b adb shell settings put system accelerometer_rotation 1 > nul 2>&1");
                    std::cout << "[ROTATE] Auto rotate ON" << std::endl;
                }
            }

            // LEFT CLICK = tap or swipe
            if (event.type == sf::Event::MouseButtonPressed) {
                if (event.mouseButton.button == sf::Mouse::Left) {
                    mousePressed = true;
                    pressX = event.mouseButton.x;
                    pressY = event.mouseButton.y;
                }
                // RIGHT CLICK = back
                if (event.mouseButton.button == sf::Mouse::Right) {
                    system("start /b adb shell input keyevent 4 > nul 2>&1");
                    std::cout << "[TOUCH] Back" << std::endl;
                }
            }

            if (event.type == sf::Event::MouseButtonReleased) {
                if (event.mouseButton.button == sf::Mouse::Left
                    && mousePressed)
                {
                    int rx = event.mouseButton.x;
                    int ry = event.mouseButton.y;
                    int dx = rx - pressX;
                    int dy = ry - pressY;
                    int dist = (int)sqrt((float)(dx*dx + dy*dy));

                    if (dist < 15) {
                        sendTouch(pressX, pressY);
                        std::cout << "[TOUCH] Tap "
                            << pressX << ","
                            << pressY << std::endl;
                    } else {
                        sendSwipe(pressX, pressY, rx, ry);
                        std::cout << "[TOUCH] Swipe" << std::endl;
                    }
                    mousePressed = false;
                }
            }

            // SCROLL = swipe
            if (event.type == sf::Event::MouseWheelScrolled) {
                int mx = event.mouseWheelScroll.x;
                int my = event.mouseWheelScroll.y;
                if (event.mouseWheelScroll.delta > 0) {
                    sendSwipe(mx, my + 150, mx, my - 150);
                } else {
                    sendSwipe(mx, my - 150, mx, my + 150);
                }
            }
        }

        if (!window.isOpen()) break;

        // Receive frame
        uint8_t sizeBuf[4] = {0,0,0,0};
        std::size_t totalRead = 0;

        while (totalRead < 4) {
            std::size_t got = 0;
            auto status = socket.receive(
                sizeBuf + totalRead,
                4 - totalRead, got
            );
            if (status == sf::Socket::Disconnected) {
                std::cout << "[!] Phone disconnected" << std::endl;
                goto done;
            }
            if (status == sf::Socket::Done)
                totalRead += got;
        }

        {
            uint32_t frameSize =
                ((uint32_t)sizeBuf[0] << 24) |
                ((uint32_t)sizeBuf[1] << 16) |
                ((uint32_t)sizeBuf[2] << 8)  |
                ((uint32_t)sizeBuf[3]);

            if (frameSize == 0 || frameSize > 15000000)
                continue;

            data.resize(frameSize);
            std::size_t total = 0;

            while (total < frameSize) {
                std::size_t got = 0;
                auto status = socket.receive(
                    data.data() + total,
                    frameSize - total, got
                );
                if (status == sf::Socket::Disconnected)
                    goto done;
                if (status == sf::Socket::Done)
                    total += got;
            }

            if (texture.loadFromMemory(
                data.data(), data.size()
            )) {
                sprite.setTexture(texture, true);
                float scaleX = (float)winWidth /
                    texture.getSize().x;
                float scaleY = (float)winHeight /
                    texture.getSize().y;
                sprite.setScale(scaleX, scaleY);
                window.clear(sf::Color::Black);
                window.draw(sprite);
                window.display();
            }
        }
    }

    done:
    std::cout << "[*] Done." << std::endl;
    system("pause");
    return 0;
}
