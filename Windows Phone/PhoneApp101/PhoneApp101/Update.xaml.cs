using System;
using System.Collections.Generic;
using System.Linq;
using System.Net;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Documents;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Shapes;
using Microsoft.Phone.Controls;
using System.IO;
using System.Runtime.Serialization;
using Microsoft.Phone.Shell;
using System.IO.IsolatedStorage;
using System.Windows.Media.Imaging;

namespace PhoneApp101
{
    public partial class Page2 : PhoneApplicationPage
    {
        [DataContract]
        public class FetchItem
        {
            public FetchItem() { }
            public FetchItem(string min, string dataAge, string line1, string line2)
            {
                this.min = min;
                this.dataAge = dataAge;
                this.line2 = line2;
                this.line1 = line1;
            }
            [DataMember]
            public string min { get; set; }
            [DataMember]
            public string dataAge { get; set; }
            [DataMember]
            public string line1 { get; set; }
            [DataMember]
            public string line2 { get; set; }
        }

        public Page2()
        {
            InitializeComponent();
        }



        void webClient_OpenReadCompleted(object sender, OpenReadCompletedEventArgs e)
        {

            if (e.Cancelled) return;
            if (e.Error != null)
            {
                MessageBox.Show("An error occured while fetching data. Please check your network connectivity and try again later.");
                return;
            }

            FetchItem i = new FetchItem();
            System.Runtime.Serialization.Json.DataContractJsonSerializer serializer = new System.Runtime.Serialization.Json.DataContractJsonSerializer(i.GetType());
            i = serializer.ReadObject(e.Result) as FetchItem;


            String id = e.UserState as String;
            bool useBack = (bool)IsolatedStorageSettings.ApplicationSettings["useBack" + id];
            bool metro = (bool)IsolatedStorageSettings.ApplicationSettings["subway" + id];
            SystemTray.ProgressIndicator.IsVisible = false;

    
            WindowsPhoneControl1 frontTile = new WindowsPhoneControl1();
            WindowsPhoneControlBack backTile = null;
      
            frontTile.Measure(new Size(173, 173));
            frontTile.Arrange(new Rect(0, 0, 173, 173));
          

            var isf = IsolatedStorageFile.GetUserStoreForApplication();
            var filename = "/Shared/ShellContent/tile" + id + ".jpg";
            var filenameb = "/Shared/ShellContent/tileb" + id + ".jpg";
            if (!isf.DirectoryExists("/Shared/ShellContent"))
            {
                isf.CreateDirectory("/Shared/ShellContent");
            }

            if (isf.FileExists(filename))
            {
                isf.DeleteFile(filename);
            }

            if (useBack && isf.FileExists(filenameb))
            {
                isf.DeleteFile(filenameb);
            }



            

            
            ShellTile TileToFind = ShellTile.ActiveTiles.FirstOrDefault(x => x.NavigationUri.ToString().Contains("id=" + id));

            if (this.reset && TileToFind != null)
            {
                TileToFind.Delete();
                TileToFind = null;
            }

            StandardTileData td = new StandardTileData();
            
            bool create = TileToFind == null;
            
            if (i.min != null && i.min.Contains(" "))
            {
                int c = i.min.IndexOf(" ");
                String s = i.min.Substring(0, c);
                td.Count = 0;
            }
            String name = IsolatedStorageSettings.ApplicationSettings["name" + id] as String;


          //  MessageBox.Show("An error occured while fetching data. Please check your network connectivity and try again later."+(frontTile.line1 == null));
            frontTile.line1.Text = i.line1;
            frontTile.minline.Text =  i.min;
            frontTile.title.Text = name;

            if (metro)
                frontTile.subIMG.Visibility = System.Windows.Visibility.Visible;
            else
                frontTile.subIMG.Visibility = System.Windows.Visibility.Collapsed;
          
            frontTile.timeStampText.Text = "Uppdaterad "+ String.Format("{0:t}", DateTime.Now);  


            

            //frontTile.line1.Text = "test";

            var bmp = new WriteableBitmap(173, 173);
            bmp.Render(frontTile, null);
            bmp.Invalidate();            

            using (var stream = isf.OpenFile(filename, System.IO.FileMode.OpenOrCreate))
            {
                bmp.SaveJpeg(stream, 173, 173, 0, 100);
            }

            td.BackgroundImage = new Uri("isostore:" + filename, UriKind.Absolute);


            if (useBack)
            {
                backTile = new WindowsPhoneControlBack();
                backTile.title.Text = frontTile.title.Text;
                backTile.timeStampText.Text = frontTile.timeStampText.Text;
                backTile.minline.Text = i.line2;


                if (metro)
                    backTile.subIMG.Visibility = System.Windows.Visibility.Visible;
                else
                    backTile.subIMG.Visibility = System.Windows.Visibility.Collapsed;

                bmp = new WriteableBitmap(173, 173);
                bmp.Render(backTile, null);
                bmp.Invalidate();

                using (var stream = isf.OpenFile(filenameb, System.IO.FileMode.OpenOrCreate))
                {
                    bmp.SaveJpeg(stream, 173, 173, 0, 100);
                }
                td.BackBackgroundImage = new Uri("isostore:" + filenameb, UriKind.Absolute);
            }

            IsolatedStorageSettings.ApplicationSettings["ok" + id] = true;

            if (create)
                ShellTile.Create(new Uri("/Update.xaml?id=" + id, UriKind.Relative), td);
            else
            {                    
                TileToFind.Update(td);
                NavigationService.GoBack();
            }


        }


        public void updateTile(String id)
        {
            SystemTray.ProgressIndicator.IsVisible = true;
            SystemTray.ProgressIndicator.Text = "Fetching tile data..";
            String sid = IsolatedStorageSettings.ApplicationSettings["sid" + id] as String;
            bool metro = (bool)IsolatedStorageSettings.ApplicationSettings["subway" + id];
            int index = (int)IsolatedStorageSettings.ApplicationSettings["subindex" + id];
            String dep = (String)IsolatedStorageSettings.ApplicationSettings["dep" + id];

            String url = "http://anka.locutus.se/F?sid=" + sid;

            if (metro)
                url = url + "&t=1&a=1&wp=1&i=" + index;
            else
                url = url + "&t=3&wp=1&a=1" + dep;

            WebClient w = new WebClient();
            w.OpenReadCompleted += new OpenReadCompletedEventHandler(webClient_OpenReadCompleted);
            w.OpenReadAsync(new Uri(url), id);


            IsolatedStorageSettings.ApplicationSettings.Save();
        }


        private bool reset = false;

        protected override void OnNavigatedTo(System.Windows.Navigation.NavigationEventArgs e)
        {
            base.OnNavigatedTo(e);

            string id = null;
            string rst = null;

            if (NavigationContext.QueryString.TryGetValue("id", out id))
            {
                this.reset = NavigationContext.QueryString.TryGetValue("reset", out rst);
                updateTile(id);
            }
            else
            {
                NavigationService.GoBack();
            }

        }
    }
}