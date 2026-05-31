using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Text;
using System.Windows.Forms;

namespace NengueClient
{
    /// <summary>
    /// External control panel — no in-game rendering. Writes live.cfg; agent reads it every tick.
    /// </summary>
    internal sealed class ControlPanelForm : Form
    {
        private static ControlPanelForm _instance;

        private readonly string _cfgDir;
        private readonly string _liveCfg;
        private readonly string _statusPath;
        private readonly Timer _poll;
        private readonly Label _statusDot;
        private readonly Label _statusText;
        private readonly Label _detailText;

        private bool _loading;
        private CheckBox _reachOn, _velOn, _speedOn, _flyOn, _acOn;
        private TrackBar _reachVal, _velH, _velV, _speedMult, _flySpd, _unusedBar;

        public static void ShowPanel()
        {
            if (_instance == null || _instance.IsDisposed)
            {
                _instance = new ControlPanelForm();
            }
            _instance.Show();
            _instance.WindowState = FormWindowState.Normal;
            _instance.BringToFront();
            _instance.Activate();
        }

        private ControlPanelForm()
        {
            _cfgDir = Path.Combine(Path.GetTempPath(), "NengueClient");
            _liveCfg = Path.Combine(_cfgDir, "live.cfg");
            _statusPath = Path.Combine(_cfgDir, "status.txt");
            Directory.CreateDirectory(_cfgDir);

            Text = "NENGUE — Painel";
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false;
            StartPosition = FormStartPosition.Manual;
            Location = new Point(Screen.PrimaryScreen.WorkingArea.Width - 340, 80);
            ClientSize = new Size(310, 560);
            BackColor = Theme.Bg;
            ForeColor = Theme.Text;
            Font = new Font("Segoe UI", 9F);

            var header = new Panel { Dock = DockStyle.Top, Height = 72, BackColor = Theme.Header };
            header.Paint += PaintHeader;
            Controls.Add(header);

            var title = new Label
            {
                Text = "NENGUE CLIENT",
                Font = new Font("Segoe UI", 14F, FontStyle.Bold),
                ForeColor = Theme.Accent,
                Location = new Point(16, 14),
                AutoSize = true
            };
            var sub = new Label
            {
                Text = "Painel externo · cheats no jogo",
                Font = new Font("Segoe UI", 8.5F),
                ForeColor = Theme.Muted,
                Location = new Point(18, 40),
                AutoSize = true
            };
            header.Controls.Add(title);
            header.Controls.Add(sub);

            _statusDot = new Label
            {
                Text = "●",
                Font = new Font("Segoe UI", 14F, FontStyle.Bold),
                ForeColor = Theme.Warn,
                Location = new Point(16, 82),
                AutoSize = true
            };
            _statusText = new Label
            {
                Text = "Aguardando injeção...",
                ForeColor = Theme.Text,
                Location = new Point(36, 84),
                AutoSize = true
            };
            _detailText = new Label
            {
                Text = "",
                ForeColor = Theme.Muted,
                Location = new Point(16, 104),
                Size = new Size(278, 32),
                Font = new Font("Segoe UI", 8F)
            };
            Controls.Add(_statusDot);
            Controls.Add(_statusText);
            Controls.Add(_detailText);

            int y = 138;
            y = AddModule("Reach", "Distância de ataque", y, out _reachOn, out _reachVal, 30, 60, 60, "3.0", "6.0");
            y = AddModule("Velocity", "Knockback H / V", y, out _velOn, out _velH, 0, 100, 0, "0%", "100%");
            y += 4;
            _velV = AddSubSlider(y, 0, 100, 0, "V");
            y += 52;
            y = AddModule("Speed", "Multiplicador no chão", y, out _speedOn, out _speedMult, 10, 30, 16, "1.0x", "3.0x");
            y = AddModule("Fly", "Espaço = subir · Shift = descer", y, out _flyOn, out _flySpd, 2, 20, 6, "0.2", "2.0");
            y = AddModule("AutoClick", "Clique esquerdo segurado", y, out _acOn, out _unusedBar, 0, 0, 0, "", "");

            var hint = new Label
            {
                Text = "Alterações salvam na hora.\nEntre no mundo para os cheats aplicarem.",
                ForeColor = Theme.Muted,
                Location = new Point(16, y + 8),
                Size = new Size(278, 36),
                Font = new Font("Segoe UI", 8F)
            };
            Controls.Add(hint);

            LoadConfig();
            WireEvents();
            SaveConfig();

            _poll = new Timer { Interval = 400 };
            _poll.Tick += (s, e) => PollStatus();
            _poll.Start();
            PollStatus();

            FormClosing += (s, e) => { e.Cancel = true; Hide(); };
        }

        private int AddModule(string name, string desc, int y, out CheckBox toggle, out TrackBar bar,
            int barMin, int barMax, int barDefault, string minLbl, string maxLbl)
        {
            var card = new Panel
            {
                Location = new Point(12, y),
                Size = new Size(286, barMin == 0 && barMax == 0 ? 52 : 78),
                BackColor = Theme.Card
            };
            card.Paint += PaintCard;
            Controls.Add(card);

            toggle = new CheckBox
            {
                Text = name,
                ForeColor = Theme.Text,
                Font = new Font("Segoe UI", 10F, FontStyle.Bold),
                Location = new Point(12, 8),
                AutoSize = true,
                FlatStyle = FlatStyle.Flat,
                BackColor = Theme.Card
            };
            card.Controls.Add(toggle);

            var d = new Label
            {
                Text = desc,
                ForeColor = Theme.Muted,
                Location = new Point(14, 28),
                AutoSize = true,
                Font = new Font("Segoe UI", 7.5F)
            };
            card.Controls.Add(d);

            if (barMin == 0 && barMax == 0)
            {
                bar = null;
                return y + 58;
            }

            bar = new TrackBar
            {
                Minimum = barMin,
                Maximum = barMax,
                Value = barDefault,
                TickFrequency = (barMax - barMin) / 5,
                Location = new Point(8, 44),
                Size = new Size(270, 32),
                BackColor = Theme.Card
            };
            card.Controls.Add(bar);

            var valLbl = new Label
            {
                Name = "val_" + name,
                Text = FormatBar(name, bar.Value),
                ForeColor = Theme.AccentSoft,
                Location = new Point(220, 10),
                AutoSize = true,
                Font = new Font("Segoe UI", 8F, FontStyle.Bold)
            };
            card.Controls.Add(valLbl);

            TrackBar trackRef = bar;
            bar.ValueChanged += (s, e) =>
            {
                valLbl.Text = FormatBar(name, trackRef.Value);
            };

            return y + 86;
        }

        private TrackBar AddSubSlider(int y, int min, int max, int def, string tag)
        {
            var p = new Panel
            {
                Location = new Point(12, y),
                Size = new Size(286, 44),
                BackColor = Theme.Card
            };
            p.Paint += PaintCard;
            Controls.Add(p);

            var lbl = new Label
            {
                Text = "  " + tag,
                ForeColor = Theme.Muted,
                Location = new Point(8, 4),
                AutoSize = true
            };
            p.Controls.Add(lbl);

            var bar = new TrackBar
            {
                Minimum = min,
                Maximum = max,
                Value = def,
                Location = new Point(8, 14),
                Size = new Size(270, 32),
                BackColor = Theme.Card
            };
            p.Controls.Add(bar);

            var valLbl = new Label
            {
                Text = def + "%",
                ForeColor = Theme.AccentSoft,
                Location = new Point(240, 4),
                AutoSize = true
            };
            p.Controls.Add(valLbl);
            bar.ValueChanged += (s, e) => valLbl.Text = bar.Value + "%";
            return bar;
        }

        private static string FormatBar(string module, int v)
        {
            switch (module)
            {
                case "Reach": return (v / 10.0).ToString("0.0");
                case "Speed": return (v / 10.0).ToString("0.0") + "x";
                case "Fly": return (v / 10.0).ToString("0.0");
                default: return v + "%";
            }
        }

        private void WireEvents()
        {
            EventHandler save = (s, e) => { if (!_loading) SaveConfig(); };
            _reachOn.CheckedChanged += save;
            _velOn.CheckedChanged += save;
            _speedOn.CheckedChanged += save;
            _flyOn.CheckedChanged += save;
            _acOn.CheckedChanged += save;
            _reachVal.ValueChanged += save;
            _velH.ValueChanged += save;
            _velV.ValueChanged += save;
            _speedMult.ValueChanged += save;
            _flySpd.ValueChanged += save;
        }

        private void LoadConfig()
        {
            _loading = true;
            var p = ReadProps(_liveCfg);
            if (p.Count == 0)
            {
                string alt = Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
                    ".minecraft", "nengueclient.cfg");
                p = ReadProps(alt);
            }

            _reachOn.Checked = GetBool(p, "reach.enabled", true);
            _reachVal.Value = (int)(GetDouble(p, "reach.value", 6.0) * 10);
            _velOn.Checked = GetBool(p, "velocity.enabled", true);
            _velH.Value = (int)GetDouble(p, "velocity.horizontal", 100);
            _velV.Value = (int)GetDouble(p, "velocity.vertical", 100);
            _speedOn.Checked = GetBool(p, "speed.enabled", false);
            _speedMult.Value = (int)(GetDouble(p, "speed.mult", 1.6) * 10);
            _flyOn.Checked = GetBool(p, "fly.enabled", false);
            _flySpd.Value = (int)(GetDouble(p, "fly.speed", 0.6) * 10);
            _acOn.Checked = GetBool(p, "autoclick.enabled", false);
            _loading = false;
            SaveConfig();
        }

        private void SaveConfig()
        {
            var sb = new StringBuilder();
            sb.AppendLine("# NENGUE CLIENT live");
            sb.AppendLine("reach.enabled=" + _reachOn.Checked.ToString().ToLower());
            sb.AppendLine("reach.value=" + (_reachVal.Value / 10.0).ToString("0.0", System.Globalization.CultureInfo.InvariantCulture));
            sb.AppendLine("velocity.enabled=" + _velOn.Checked.ToString().ToLower());
            sb.AppendLine("velocity.horizontal=" + _velH.Value);
            sb.AppendLine("velocity.vertical=" + _velV.Value);
            sb.AppendLine("speed.enabled=" + _speedOn.Checked.ToString().ToLower());
            sb.AppendLine("speed.mult=" + (_speedMult.Value / 10.0).ToString("0.0", System.Globalization.CultureInfo.InvariantCulture));
            sb.AppendLine("fly.enabled=" + _flyOn.Checked.ToString().ToLower());
            sb.AppendLine("fly.speed=" + (_flySpd.Value / 10.0).ToString("0.0", System.Globalization.CultureInfo.InvariantCulture));
            sb.AppendLine("autoclick.enabled=" + _acOn.Checked.ToString().ToLower());
            sb.AppendLine("autoclick.min=10");
            sb.AppendLine("autoclick.max=14");
            try
            {
                File.WriteAllText(_liveCfg, sb.ToString(), Encoding.UTF8);
                string primary = Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
                    ".minecraft", "nengueclient.cfg");
                File.WriteAllText(primary, sb.ToString(), Encoding.UTF8);
            }
            catch { }
        }

        private void PollStatus()
        {
            try
            {
                if (!File.Exists(_statusPath))
                {
                    SetStatus(Theme.Warn, "Agent não detectado", "Injete pelo launcher primeiro.");
                    return;
                }
                var lines = File.ReadAllLines(_statusPath);
                bool player = false, hook = false, mc = false;
                string build = "?", err = "", motion = "", bind = "";
                int modules = 0;
                foreach (var line in lines)
                {
                    if (line.StartsWith("player=true")) player = true;
                    if (line.StartsWith("hook=true")) hook = true;
                    if (line.StartsWith("minecraft=true")) mc = true;
                    if (line.StartsWith("build=")) build = line.Substring(6);
                    if (line.StartsWith("error=") && line.Length > 6) err = line.Substring(6);
                    if (line.StartsWith("motion_mode=")) motion = line.Substring(12);
                    if (line.StartsWith("bind=")) bind = line.Substring(5);
                    if (line.StartsWith("modules=")) int.TryParse(line.Substring(8), out modules);
                }
                if (player)
                {
                    string extra = string.IsNullOrEmpty(bind) ? "" : " · " + bind;
                    SetStatus(Theme.Ok, "Conectado · cheats rodando", build + " · " + motion + extra);
                }
                else if (mc && hook)
                {
                    SetStatus(Theme.AccentSoft, "Injetado · entre no mundo", build + (string.IsNullOrEmpty(err) ? "" : " · " + err));
                }
                else if (hook)
                {
                    SetStatus(Theme.Warn, "Hook ok · aguardando MC", build);
                }
                else
                {
                    SetStatus(Theme.Warn, "Agent carregado · sem hook", "Entre no mundo e reinjete se necessário.");
                }
            }
            catch { }
        }

        private void SetStatus(Color dot, string main, string detail)
        {
            _statusDot.ForeColor = dot;
            _statusText.Text = main;
            _detailText.Text = detail;
        }

        private static System.Collections.Generic.Dictionary<string, string> ReadProps(string path)
        {
            var d = new System.Collections.Generic.Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            if (!File.Exists(path)) return d;
            foreach (var line in File.ReadAllLines(path))
            {
                if (string.IsNullOrWhiteSpace(line) || line.StartsWith("#")) continue;
                int i = line.IndexOf('=');
                if (i <= 0) continue;
                d[line.Substring(0, i).Trim()] = line.Substring(i + 1).Trim();
            }
            return d;
        }

        private static bool GetBool(System.Collections.Generic.Dictionary<string, string> p, string k, bool def)
        {
            string v;
            return p.TryGetValue(k, out v) ? "true".Equals(v, StringComparison.OrdinalIgnoreCase) : def;
        }

        private static double GetDouble(System.Collections.Generic.Dictionary<string, string> p, string k, double def)
        {
            string v;
            double r;
            return p.TryGetValue(k, out v) && double.TryParse(v, System.Globalization.NumberStyles.Any,
                System.Globalization.CultureInfo.InvariantCulture, out r) ? r : def;
        }

        private static void PaintHeader(object sender, PaintEventArgs e)
        {
            var g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            using (var brush = new LinearGradientBrush(new Rectangle(0, 0, 400, 72),
                Theme.Header, Theme.Bg, 90f))
                g.FillRectangle(brush, 0, 0, 400, 72);
            using (var pen = new Pen(Theme.Accent, 2))
                g.DrawLine(pen, 0, 70, 400, 70);
        }

        private static void PaintCard(object sender, PaintEventArgs e)
        {
            var p = (Panel)sender;
            var g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            using (var path = RoundedRect(0, 0, p.Width - 1, p.Height - 1, 10))
            {
                using (var fill = new SolidBrush(Theme.Card))
                    g.FillPath(fill, path);
                using (var border = new Pen(Theme.Border))
                    g.DrawPath(border, path);
            }
        }

        private static GraphicsPath RoundedRect(int x, int y, int w, int h, int r)
        {
            var path = new GraphicsPath();
            path.AddArc(x, y, r, r, 180, 90);
            path.AddArc(x + w - r, y, r, r, 270, 90);
            path.AddArc(x + w - r, y + h - r, r, r, 0, 90);
            path.AddArc(x, y + h - r, r, r, 90, 90);
            path.CloseFigure();
            return path;
        }

        private static class Theme
        {
            public static readonly Color Bg = Color.FromArgb(8, 9, 18);
            public static readonly Color Header = Color.FromArgb(14, 12, 32);
            public static readonly Color Card = Color.FromArgb(18, 18, 30);
            public static readonly Color Border = Color.FromArgb(55, 45, 110);
            public static readonly Color Text = Color.FromArgb(220, 220, 240);
            public static readonly Color Muted = Color.FromArgb(110, 110, 145);
            public static readonly Color Accent = Color.FromArgb(170, 90, 255);
            public static readonly Color AccentSoft = Color.FromArgb(140, 120, 255);
            public static readonly Color Ok = Color.FromArgb(60, 220, 120);
            public static readonly Color Warn = Color.FromArgb(255, 180, 60);
        }
    }
}
