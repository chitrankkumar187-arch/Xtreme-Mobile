#pragma once

#include <functional>

class Button : public Widget
{
public:
    Button(const std::string& caption, float font_size = 0.0f);

    const std::string& caption() const
    {
        return m_label->text();
    }

    void setCaption(const std::string& caption)
    {
        m_label->setText(caption);
    }

    std::function<void()> callback()
    {
        return m_callback;
    }

    void setCallback(const std::function<void()>& callback)
    {
        m_callback = callback;
    }

    void setColor(const ImColor& color)
    {
        m_color = color;
    }

    void setColorFocused(const ImColor& color)
    {
        m_colorFocused = color;
    }

    void setCaptionColor(const ImColor& color)
    {
        m_label->setColor(color);
    }

    virtual void performLayout() override;
    virtual void draw(ImGuiRenderer* renderer) override;
    virtual void touchPopEvent() override;

private:
    Label* m_label;
    std::function<void()> m_callback;

    ImColor m_color;
    ImColor m_colorFocused;
};

class CButton : public Widget
{
public:
    CButton(const std::string& caption, float font_size = 0.0f);

    const std::string& caption() const
    {
        return m_label->text();
    }

    void setCaption(const std::string& caption)
    {
        m_label->setText(caption);
    }

    std::function<void()> callback()
    {
        return m_callback;
    }

    void setCallback(const std::function<void()>& callback)
    {
        m_callback = callback;
    }

    void setColor(const ImColor& color)
    {
        m_color = color;
    }

    void setColorFocused(const ImColor& color)
    {
        m_colorFocused = color;
    }

    void setAVisible(bool v)
    {
        m_AVisible = v;
    }

    // Set an icon/texture for this button.
    void setTexture(RwTexture* texture)
    {
        m_texture = texture;
    }

    // Hide the text label and use only the texture.
    void setTextureMode(bool enabled)
    {
        m_textureMode = enabled;

        if (m_label)
            m_label->setVisible(!enabled);
    }

    // Draw a built-in vector icon instead of the text label:
    // 1 = power (engine), 2 = padlock, 3 = headlights
    void setIconType(int type)
    {
        m_iconType = type;
        if (m_label)
            m_label->setVisible(type == 0);
    }

    // Hold-to-activate: callback fires after holding 1 second,
    // with a progress bar drawn under the button.
    void setHoldCallback(const std::function<void()>& callback)
    {
        m_holdCallback = callback;
    }

    virtual void performLayout() override;
    virtual void draw(ImGuiRenderer* renderer) override;
    virtual void touchPushEvent() override;
    virtual void touchPopEvent() override;

private:
    Label* m_label;
    std::function<void()> m_callback;
    std::function<void()> m_holdCallback;
    uint32_t m_holdStart = 0;
    bool m_holdFired = false;

    ImColor m_color;
    ImColor m_colorFocused;

    bool m_AVisible = false;

    RwTexture* m_texture = nullptr;
    bool m_textureMode = false;
    int m_iconType = 0;
};

// >> Button
class OButton : public Widget
{
public:
    OButton(const std::string& caption, float font_size = 0.0f);

    const std::string& caption() const
    {
        return m_label->text();
    }

    void setCaption(const std::string& caption)
    {
        m_label->setText(caption);
    }

    std::function<void()> callback()
    {
        return m_callback;
    }

    void setCallback(const std::function<void()>& callback)
    {
        m_callback = callback;
    }

    void setColor(const ImColor& color)
    {
        m_color = color;
    }

    void setColorFocused(const ImColor& color)
    {
        m_colorFocused = color;
    }

    virtual void performLayout() override;
    virtual void draw(ImGuiRenderer* renderer) override;
    virtual void touchPopEvent() override;

private:
    Label* m_label;
    std::function<void()> m_callback;

    ImColor m_color;
    ImColor m_colorFocused;
};
