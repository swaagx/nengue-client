using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Reflection;
using System.Text;
using System.Windows.Forms;

namespace NengueClient
{
    internal static class Program
    {
        [STAThread]
        private static void Main()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new InjectorForm());
        }
    }

    internal static class AgentProbe
    {
        public static string LogPath = Path.Combine(Path.GetTempPath(), "NengueClient", "agent.log");

        public static bool IsInjected()
        {
            foreach (var p in MarkPaths())
                if (File.Exists(p)) return true;
            return false;
        }

        public static string[] MarkPaths()
        {
            return new[]
            {
                Path.Combine(Path.GetTempPath(), "NengueClient", "injected.mark"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft", "injected.mark"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), ".minecraft", "injected.mark")
            };
        }

        public static string ReadAgentLogTail()
        {
            try
            {
                if (!File.Exists(LogPath)) return "";
                var lines = File.ReadAllLines(LogPath);
                if (lines.Length == 0) return "";
                var sb = new StringBuilder();
                for (int i = Math.Max(0, lines.Length - 5); i < lines.Length; i++)
                    sb.AppendLine(lines[i]);
                return sb.ToString().Trim();
            }
            catch { return ""; }
        }
    }

    internal static class EmbeddedPayload
    {
        private static string _dir;
        private static string _agentJar;
        private static string _jattachExe;
        private static string _attachHelperJar;

        public static string AgentJar { get { return Ensure(true); } }
        public static string JattachExe { get { Ensure(false); return _jattachExe; } }
        public static string AttachHelperJar { get { Ensure(false); return _attachHelperJar; } }

        private static string Ensure(bool forceAgent)
        {
            _dir = Path.Combine(Path.GetTempPath(), "NengueClient");
            Directory.CreateDirectory(_dir);
            _agentJar = Path.Combine(_dir, "nengue-agent.jar");
            _jattachExe = Path.Combine(_dir, "jattach.exe");
            _attachHelperJar = Path.Combine(_dir, "attach-helper.jar");
            if (forceAgent || !File.Exists(_agentJar))
                Extract("nengue_agent.jar", _agentJar, true);
            if (!File.Exists(_attachHelperJar))
                Extract("attach_helper.jar", _attachHelperJar, true);
            if (!File.Exists(_jattachExe))
                Extract("jattach.exe", _jattachExe, false);
            return _agentJar;
        }

        private static void Extract(string suffix, string dest, bool always)
        {
            if (always && File.Exists(dest))
            {
                try { File.Delete(dest); } catch { }
            }
            var asm = Assembly.GetExecutingAssembly();
            string res = null;
            foreach (var n in asm.GetManifestResourceNames())
                if (n.EndsWith(suffix, StringComparison.OrdinalIgnoreCase)) { res = n; break; }
            if (res == null) throw new FileNotFoundException(suffix);
            using (var inStream = asm.GetManifestResourceStream(res))
            using (var outStream = File.Create(dest))
                inStream.CopyTo(outStream);
        }
    }

    internal sealed class InjectorForm : Form
    {
        private readonly ListBox _list;
        private readonly Label _status;
        private readonly Label _detail;
        private readonly ProgressBar _bar;

        public InjectorForm()
        {
            Text = "NENGUE CLIENT";
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false;
            StartPosition = FormStartPosition.CenterScreen;
            ClientSize = new Size(500, 340);
            BackColor = Color.FromArgb(12, 12, 18);
            ForeColor = Color.White;

            Controls.Add(Lbl("NENGUE CLIENT", 22, FontStyle.Bold, Color.FromArgb(255, 45, 85), 18, 14));
            Controls.Add(Lbl("Injetor + painel externo de cheats", 9, FontStyle.Regular, Color.FromArgb(150, 150, 170), 20, 52));

            _status = Lbl("Status: abra o Minecraft e clique INJETAR", 10, FontStyle.Bold, Color.FromArgb(120, 200, 255), 18, 78);

            _list = new ListBox
            {
                Location = new Point(18, 108),
                Size = new Size(464, 120),
                BackColor = Color.FromArgb(22, 22, 30),
                ForeColor = Color.White,
                BorderStyle = BorderStyle.FixedSingle,
                Font = new Font("Consolas", 9)
            };

            _detail = Lbl("Apos inject: abre o PAINEL externo -> liga Reach, Fly, etc.\nFly = Espaco/Shift no jogo", 9, FontStyle.Regular, Color.FromArgb(170, 170, 190), 18, 238);
            _detail.Size = new Size(464, 36);

            _bar = new ProgressBar { Location = new Point(18, 282), Size = new Size(464, 6) };

            var refresh = Btn("ATUALIZAR", Color.FromArgb(60, 60, 80), 18, 298, 150);
            refresh.Click += (s, e) => RefreshList();

            var panelBtn = Btn("PAINEL", Color.FromArgb(90, 50, 160), 178, 298, 150);
            panelBtn.Click += (s, e) => ControlPanelForm.ShowPanel();

            var inject = Btn("INJETAR", Color.FromArgb(230, 40, 75), 338, 298, 144);
            inject.Click += (s, e) => Inject();

            Controls.Add(_list);
            Controls.Add(_detail);
            Controls.Add(_bar);
            Controls.Add(refresh);
            Controls.Add(panelBtn);
            Controls.Add(inject);

            Load += (s, e) => RefreshList();
        }

        private static Label Lbl(string t, int sz, FontStyle st, Color c, int x, int y)
        {
            return new Label { Text = t, Font = new Font("Segoe UI", sz, st), ForeColor = c, Location = new Point(x, y), AutoSize = true };
        }

        private static Button Btn(string t, Color bg, int x, int y, int w)
        {
            var b = new Button
            {
                Text = t, FlatStyle = FlatStyle.Flat, BackColor = bg, ForeColor = Color.White,
                Size = new Size(w, 38), Location = new Point(x, y), Cursor = Cursors.Hand,
                Font = new Font("Segoe UI", 9, FontStyle.Bold)
            };
            b.FlatAppearance.BorderSize = 0;
            return b;
        }

        private void RefreshList()
        {
            _list.Items.Clear();
            McProcess pick = null;
            int bestScore = -1;
            foreach (var p in Process.GetProcessesByName("javaw"))
                TryAdd(p, ref pick, ref bestScore);
            foreach (var p in Process.GetProcessesByName("java"))
                TryAdd(p, ref pick, ref bestScore);
            if (_list.Items.Count == 0)
                _list.Items.Add("Nenhum Java - abra o Minecraft!");
            else if (pick != null)
                _list.SelectedItem = pick;
            _status.Text = "Status: " + _list.Items.Count + " processo(s) - escolha [MINECRAFT JOGO]";
        }

        private void TryAdd(Process p, ref McProcess pick, ref int bestScore)
        {
            try
            {
                string title = string.IsNullOrEmpty(p.MainWindowTitle) ? "(sem janela)" : p.MainWindowTitle;
                string cmd = ProcUtil.GetCommandLine(p.Id);
                int score = 0;
                if (title.IndexOf("Minecraft", StringComparison.OrdinalIgnoreCase) >= 0) score += 100;
                if (cmd.IndexOf("net.minecraft.client.main.Main", StringComparison.OrdinalIgnoreCase) >= 0) score += 300;
                if (cmd.IndexOf("--gameDir", StringComparison.OrdinalIgnoreCase) >= 0) score += 80;
                if (cmd.IndexOf("minecraft", StringComparison.OrdinalIgnoreCase) >= 0) score += 40;
                if (cmd.IndexOf("lunar", StringComparison.OrdinalIgnoreCase) >= 0) score += 120;
                if (cmd.IndexOf("badlion", StringComparison.OrdinalIgnoreCase) >= 0) score += 120;
                if (cmd.IndexOf("forge", StringComparison.OrdinalIgnoreCase) >= 0) score += 60;
                if (cmd.IndexOf("fabric", StringComparison.OrdinalIgnoreCase) >= 0) score += 60;
                if (title.IndexOf("Launcher", StringComparison.OrdinalIgnoreCase) >= 0) score -= 200;

                string tag = score >= 100 ? " [MINECRAFT JOGO]" : (score >= 40 ? " [talvez MC?]" : "");
                var item = new McProcess { Pid = p.Id, Title = "PID " + p.Id + " | " + title + tag + " (score " + score + ")" };
                _list.Items.Add(item);
                if (score > bestScore) { bestScore = score; pick = item; }
            }
            catch { }
        }

        private void Inject()
        {
            var sel = _list.SelectedItem as McProcess;
            if (sel == null) { Fail("Selecione um processo Java!"); return; }

            _bar.Value = 10;
            _status.Text = "Status: injetando...";
            Application.DoEvents();

            string jar, jattach, helper;
            try
            {
                jar = EmbeddedPayload.AgentJar;
                jattach = EmbeddedPayload.JattachExe;
                helper = EmbeddedPayload.AttachHelperJar;
            }
            catch (Exception ex) { Fail(ex.Message); return; }

            foreach (var m in AgentProbe.MarkPaths())
            { try { if (File.Exists(m)) File.Delete(m); } catch { } }
            try
            {
                string dir = Path.Combine(Path.GetTempPath(), "NengueClient");
                string log = Path.Combine(dir, "agent.log");
                string st = Path.Combine(dir, "status.txt");
                if (File.Exists(log)) File.Delete(log);
                if (File.Exists(st)) File.Delete(st);
            }
            catch { }

            string jarPath = jar.Replace('/', '\\');
            string output = "";
            string java = ProcUtil.FindJavaForPid(sel.Pid);

            if (!string.IsNullOrEmpty(java) && File.Exists(helper))
                output += Run(java, "-jar \"" + helper + "\" " + sel.Pid + " \"" + jarPath + "\"") + "\n";

            if (!AgentProbe.IsInjected())
                output += Run(jattach, sel.Pid + " load instrument false \"" + jarPath + "\"") + "\n";

            _bar.Value = 70;
            bool ok = false;
            for (int i = 0; i < 40; i++)
            {
                System.Threading.Thread.Sleep(250);
                if (AgentProbe.IsInjected()) { ok = true; }
            }
            for (int i = 0; i < 20; i++)
            {
                System.Threading.Thread.Sleep(500);
                string summary = ReadStatusSummary();
                if (summary.IndexOf("hook_on=", StringComparison.OrdinalIgnoreCase) >= 0
                    && !summary.Contains("hook_on=none"))
                    break;
            }
            string finalSummary = ReadStatusSummary();
            _bar.Value = 100;

            if (ok)
            {
                _status.ForeColor = Color.FromArgb(80, 255, 120);
                _status.Text = "Status: INJETADO!";
                _detail.Text = finalSummary;
                if (finalSummary.IndexOf("PROCESSO ERRADO", StringComparison.OrdinalIgnoreCase) >= 0
                    || finalSummary.IndexOf("scan_mc_named=0", StringComparison.OrdinalIgnoreCase) >= 0)
                {
                    MessageBox.Show("Injetado no Java, mas NAO e o processo do JOGO!\n\nSelecione o javaw com [MINECRAFT JOGO] e score mais alto.\n\n" + finalSummary,
                        "NENGUE CLIENT", MessageBoxButtons.OK, MessageBoxIcon.Warning);
                }
                else if (finalSummary.IndexOf("hook_on=none", StringComparison.OrdinalIgnoreCase) >= 0
                    || finalSummary.IndexOf("hook=false", StringComparison.OrdinalIgnoreCase) >= 0)
                {
                    MessageBox.Show("Agent carregou mas hook falhou.\nFeche o Minecraft, reabra, entre no mundo e injete de novo.\n\n" + finalSummary,
                        "NENGUE CLIENT", MessageBoxButtons.OK, MessageBoxIcon.Warning);
                }
                else
                {
                    ControlPanelForm.ShowPanel();
                    MessageBox.Show("Injetado!\n\nO painel de controle abriu.\nEntre no mundo e ligue os modulos.\n\n" + finalSummary,
                        "NENGUE CLIENT", MessageBoxButtons.OK, MessageBoxIcon.Information);
                }
            }
            else
            {
                _status.ForeColor = Color.FromArgb(255, 200, 80);
                _status.Text = "Status: falhou - tente outro processo";
                _detail.Text = output.Trim() + "\n\n" + AgentProbe.ReadAgentLogTail();
                MessageBox.Show("Inject falhou.\nSelecione OUTRO processo [MINECRAFT?] na lista.\n\n" + output, "NENGUE CLIENT", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
        }

        private static string ReadStatusSummary()
        {
            try
            {
                string path = Path.Combine(Path.GetTempPath(), "NengueClient", "status.txt");
                if (!File.Exists(path)) return "Entre no mundo. F6 = menu.";
                var lines = File.ReadAllLines(path);
                var sb = new StringBuilder();
                foreach (var line in lines)
                {
                    if (line.StartsWith("hook_on=") || line.StartsWith("mc_valid=")
                        || line.StartsWith("player=") || line.StartsWith("ticks=")
                        || line.StartsWith("mc_class=") || line.StartsWith("scan_")
                        || line.StartsWith("hint=") || line.StartsWith("error="))
                        sb.AppendLine(line);
                }
                sb.AppendLine("F6 / painel externo = cheats");
                return sb.ToString().Trim();
            }
            catch { return "Entre no mundo. F6 = menu."; }
        }

        private static string Run(string exe, string args)
        {
            try
            {
                var psi = new ProcessStartInfo
                {
                    FileName = exe, Arguments = args,
                    UseShellExecute = false, RedirectStandardOutput = true,
                    RedirectStandardError = true, CreateNoWindow = true
                };
                using (var p = Process.Start(psi))
                {
                    string o = p.StandardOutput.ReadToEnd() + p.StandardError.ReadToEnd();
                    p.WaitForExit(20000);
                    return o.Trim();
                }
            }
            catch (Exception ex) { return ex.Message; }
        }

        private void Fail(string msg)
        {
            _bar.Value = 0;
            _status.ForeColor = Color.FromArgb(255, 80, 80);
            _status.Text = "Status: ERRO";
            _detail.Text = msg;
            MessageBox.Show(msg, "NENGUE CLIENT", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }

        private sealed class McProcess
        {
            public int Pid;
            public string Title;
            public override string ToString() { return "PID " + Pid + " | " + Title; }
        }
    }

    internal static class ProcUtil
    {
        public static string GetCommandLine(int pid)
        {
            try
            {
                using (var s = new Process())
                {
                    s.StartInfo.FileName = "wmic";
                    s.StartInfo.Arguments = "process where processid=" + pid + " get commandline /format:list";
                    s.StartInfo.UseShellExecute = false;
                    s.StartInfo.RedirectStandardOutput = true;
                    s.StartInfo.CreateNoWindow = true;
                    s.Start();
                    string o = s.StandardOutput.ReadToEnd();
                    s.WaitForExit(3000);
                    return o ?? "";
                }
            }
            catch { return ""; }
        }

        public static string FindJavaForPid(int pid)
        {
            string cmd = GetCommandLine(pid);
            string path = ExtractExe(cmd, "javaw.exe") ?? ExtractExe(cmd, "java.exe");
            if (path != null)
            {
                string java = path.Replace("javaw.exe", "java.exe").Replace("JAVAW.EXE", "java.exe");
                if (File.Exists(java)) return java;
            }
            string[] paths = {
                @"C:\Program Files\Java\jdk-1.8\bin\java.exe",
                @"C:\Program Files\Java\jre-1.8\bin\java.exe",
                @"C:\Program Files\Eclipse Adoptium\jdk-8.0.432.6-hotspot\bin\java.exe"
            };
            foreach (var p in paths)
                if (File.Exists(p)) return p;
            return null;
        }

        private static string ExtractExe(string cmd, string name)
        {
            if (string.IsNullOrEmpty(cmd)) return null;
            int i = cmd.IndexOf(name, StringComparison.OrdinalIgnoreCase);
            if (i < 0) return null;
            int start = cmd.LastIndexOf('"', i);
            if (start < 0) start = cmd.LastIndexOf(' ', Math.Max(0, i - 1));
            if (start >= 0) start++;
            else start = 0;
            int end = cmd.IndexOf('"', i + name.Length);
            if (end < 0) end = i + name.Length;
            string seg = cmd.Substring(start, end - start).Trim('"', ' ');
            return seg.EndsWith(name, StringComparison.OrdinalIgnoreCase) ? seg : null;
        }
    }
}
