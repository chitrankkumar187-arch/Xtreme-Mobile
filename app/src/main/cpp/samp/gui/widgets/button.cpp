#include "main.h"
#include "gui/gui.h"
#include "button.h"
#include "util/CUtil.h"

extern bool OpenButton;

//============== Default Button =================//

Button::Button(const std::string& caption, float font_size)
{
    m_callback = nullptr;

    m_label =
        new Label(
            caption,
            ImColor(1.0f, 1.0f, 1.0f),
            false,
            font_size
        );

    this->addChild(m_label);

    m_color = UISettings::buttonColor();
    m_colorFocused = UISettings::buttonFocusedColor();
}

void Button::performLayout()
{
    float padding = UISettings::padding();

    m_label->performLayout();

    this->setSize(
        m_label->size() +
        ImVec2(padding * 2, padding)
    );

    m_label->setPosition(
        (size() - m_label->size()) / 2
    );
}

void Button::draw(ImGuiRenderer* renderer)
{
    renderer->drawRect(
        absolutePosition(),
        absolutePosition() + size(),
        focused()
            ? m_colorFocused
            : m_color,
        true,
        20.0f
    );

    Widget::draw(renderer);
}

void Button::touchPopEvent()
{
    if (m_callback)
        m_callback();
}


//============== Custom Button =================//

CButton::CButton(
    const std::string& caption,
    float font_size)
{
    m_callback = nullptr;

    m_label =
        new Label(
            caption,
            ImColor(1.0f, 1.0f, 1.0f),
            false,
            font_size
        );

    this->addChild(m_label);

    m_color = UISettings::buttonColor();
    m_colorFocused = UISettings::buttonFocusedColor();

    m_texture = nullptr;
    m_textureMode = false;
}

void CButton::performLayout()
{
    float padding = UISettings::padding();

    m_label->performLayout();

    if (!m_textureMode)
    {
        this->setSize(
            m_label->size() +
            ImVec2(padding * 2, padding)
        );

        m_label->setPosition(
            (size() - m_label->size()) / 2
        );
    }
}

void CButton::draw(ImGuiRenderer* renderer)
{
    if (!OpenButton && !m_AVisible)
        return;

    /*
     * Keep the existing rounded button background.
     */
    renderer->drawRect(
        absolutePosition(),
        absolutePosition() + size(),
        focused()
            ? m_colorFocused
            : m_color,
        true,
        20.0f
    );

    /*
     * Texture mode:
     * draw the icon instead of the "G" text.
     */
    if (m_textureMode && m_texture && m_texture->raster)
    {
        renderer->drawImage(
            absolutePosition(),
            absolutePosition() + size(),
            (ImTextureID)m_texture->raster
        );

        return;
    }

    if (m_iconType != 0)
    {
        // Built-in vector icons (no cache texture needed), gold on dark.
        ImVec2 pos = absolutePosition();
        ImVec2 sz = size();
        ImVec2 c = ImVec2(pos.x + sz.x * 0.5f, pos.y + sz.y * 0.5f);
        float r = (sz.x < sz.y ? sz.x : sz.y) * 0.30f;
        ImColor gold(0xFF, 0xD5, 0x4A);
        float thick = r * 0.22f;
        if (thick < 2.0f) thick = 2.0f;

        if (m_iconType == 1)
        {
            // Power symbol: arc + vertical line
            ImVec2 prev;
            for (int i = 0; i <= 24; i++)
            {
                float a = -0.6f + (float)i / 24.0f * 4.6f;
                ImVec2 pt(c.x + cosf(a) * r, c.y + sinf(a) * r);
                if (i > 0) renderer->drawLine(prev, pt, gold, thick);
                prev = pt;
            }
            renderer->drawLine(ImVec2(c.x, c.y - r * 1.25f),
                               ImVec2(c.x, c.y - r * 0.15f), gold, thick);
        }
        else if (m_iconType == 2)
        {
            // Padlock: body + shackle + keyhole
            renderer->drawRect(ImVec2(c.x - r * 0.85f, c.y - r * 0.1f),
                               ImVec2(c.x + r * 0.85f, c.y + r * 1.0f),
                               gold, true, r * 0.25f);
            ImVec2 prev;
            for (int i = 0; i <= 16; i++)
            {
                float a = 3.14159f + (float)i / 16.0f * 3.14159f;
                ImVec2 pt(c.x + cosf(a) * r * 0.55f,
                          c.y - r * 0.1f + sinf(a) * r * 0.75f);
                if (i > 0) renderer->drawLine(prev, pt, gold, thick);
                prev = pt;
            }
            renderer->drawRect(ImVec2(c.x - r * 0.14f, c.y + r * 0.28f),
                               ImVec2(c.x + r * 0.14f, c.y + r * 0.68f),
                               ImColor(0x1A, 0x1A, 0x1A), true, r * 0.14f);
        }
        else if (m_iconType == 3)
        {
            // Headlight: lamp shape + light rays
            ImVec2 prev;
            for (int i = 0; i <= 16; i++)
            {
                float a = -1.5708f + (float)i / 16.0f * 3.14159f;
                ImVec2 pt(c.x - r * 0.35f + cosf(a) * r * 0.75f,
                          c.y + sinf(a) * r * 0.95f);
                if (i > 0) renderer->drawLine(prev, pt, gold, thick);
                prev = pt;
            }
            renderer->drawLine(ImVec2(c.x - r * 0.35f, c.y - r * 0.95f),
                               ImVec2(c.x - r * 0.35f, c.y + r * 0.95f),
                               gold, thick);
            for (int i = -1; i <= 1; i++)
            {
                float y = c.y + (float)i * r * 0.62f;
                renderer->drawLine(ImVec2(c.x + r * 0.55f, y),
                                   ImVec2(c.x + r * 1.25f, y + (float)i * r * 0.28f),
                                   gold, thick);
            }
        }
        else if (m_iconType == 4)
        {
            // Interact: pointing hand (finger + palm arc)
            renderer->drawLine(ImVec2(c.x, c.y - r * 1.2f),
                               ImVec2(c.x, c.y + r * 0.1f), gold, thick * 1.4f);
            ImVec2 prev;
            for (int i = 0; i <= 20; i++)
            {
                float a = 0.3f + (float)i / 20.0f * 4.4f;
                ImVec2 pt(c.x + cosf(a) * r * 0.85f,
                          c.y + r * 0.35f + sinf(a) * r * 0.75f);
                if (i > 0) renderer->drawLine(prev, pt, gold, thick);
                prev = pt;
            }
        }

        else if (m_iconType == 5 || m_iconType == 6)
        {
            // Indicator arrows: 5 = left, 6 = right
            float dir = (m_iconType == 5) ? -1.0f : 1.0f;
            renderer->drawLine(ImVec2(c.x - dir * r * 1.1f, c.y),
                               ImVec2(c.x + dir * r * 1.1f, c.y), gold, thick);
            renderer->drawLine(ImVec2(c.x + dir * r * 1.1f, c.y),
                               ImVec2(c.x + dir * r * 0.35f, c.y - r * 0.75f), gold, thick);
            renderer->drawLine(ImVec2(c.x + dir * r * 1.1f, c.y),
                               ImVec2(c.x + dir * r * 0.35f, c.y + r * 0.75f), gold, thick);
        }

        // Hold progress bar
        if (m_holdCallback && m_holdStart != 0) // hold only, no drag needed
        {
            float frac = (float)(GetTickCount() - m_holdStart) / 1000.0f;
            if (frac > 1.0f) frac = 1.0f;
            ImVec2 barPos = ImVec2(pos.x, pos.y + sz.y + 6.0f);
            renderer->drawRect(barPos, barPos + ImVec2(sz.x, 10.0f),
                               ImColor(0x22, 0x22, 0x22, 0xCC), true, 5.0f);
            renderer->drawRect(barPos, barPos + ImVec2(sz.x * frac, 10.0f),
                               gold, true, 5.0f);
            if (frac >= 1.0f && !m_holdFired)
            {
                m_holdFired = true;
                m_holdCallback();
            }
        }
        return;
    }

    /*
     * Normal CButton behavior.
     */
    Widget::draw(renderer);
}

void CButton::touchPushEvent()
{
    m_holdStart = GetTickCount();
    m_holdFired = false;
}

void CButton::touchPopEvent()
{
    m_holdStart = 0;
    if (!OpenButton && !m_AVisible)
        return;

    if (m_holdCallback)
        return; // hold buttons fire from draw(), not on release

    if (m_callback)
        m_callback();
}


//============== OButton =================//

OButton::OButton(
    const std::string& caption,
    float font_size)
{
    m_callback = nullptr;

    m_label =
        new Label(
            caption,
            ImColor(1.0f, 1.0f, 1.0f),
            false,
            font_size
        );

    this->addChild(m_label);

    m_color = UISettings::buttonColor();
    m_colorFocused = UISettings::buttonFocusedColor();
}

void OButton::performLayout()
{
    float padding = UISettings::padding();

    m_label->performLayout();

    this->setSize(
        m_label->size() +
        ImVec2(padding * 2, padding)
    );

    m_label->setPosition(
        (size() - m_label->size()) / 2
    );
}

void OButton::draw(ImGuiRenderer* renderer)
{
    if (OpenButton)
    {
        this->setPosition(
            ImVec2(-150.0f, -150.0f)
        );

        return;
    }

    renderer->drawRect(
        absolutePosition(),
        absolutePosition() + size(),
        focused()
            ? m_colorFocused
            : m_color,
        true,
        20.0f
    );

    Widget::draw(renderer);

    this->setPosition(
        ImVec2(15.0f, 15.0f)
    );
}

void OButton::touchPopEvent()
{
    if (m_callback)
        m_callback();
}
