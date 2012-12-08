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
using System.IO.IsolatedStorage;

namespace PhoneApp101
{
    public partial class PanoramaPage1 : PhoneApplicationPage
    {
        public PanoramaPage1()
        {
            InitializeComponent();
        }




        public static String[] SettingKeys = { "sid", "subway", "subindex", "dep", "ok" };




        private void TextBox_KeyUp(object sender, KeyEventArgs e)
        {
            TextBox box = (TextBox)sender;

            if (box.Text.Length < 3)
            {
                this.autoList.Visibility = System.Windows.Visibility.Collapsed;
            }
            else
            {
                bool b = metroCheck.IsChecked == null || metroCheck.IsChecked == false;
                SuggestionItem.SuggestItems(box.Text, this.autoList, !b);
            }

        }

        private String sid = null;
        private String name = null;
       
        private void autoList_SelectionChanged(object sender, SelectionChangedEventArgs e)
        {
            if (e.AddedItems.Count > 0)
            {
                Suggestion item = e.AddedItems[0] as Suggestion;
                this.autoList.Visibility = System.Windows.Visibility.Collapsed;
                sid = item.sid;
                name = item.name;
                this.searchBox.Text = item.name;
                this.depList.Items.Clear();
            }
        }








        private void Button_Click_1(object sender, RoutedEventArgs e)
        {

            Boolean ok = false;
            int subindex = 0;

            String subName = "";
            String dep = "";
            if (!(bool)this.metroCheck.IsChecked)
            {
                string uri = "";
                int c = 1;
                foreach (var item in this.depList.Items)
                {
                    CheckBox v = item as CheckBox;
                    if ((bool)v.IsChecked)
                    {
                        uri = uri + "&d" + c + "=";
                        uri = uri + System.Uri.EscapeDataString(v.Content.ToString());
                        c++;
                        ok = true;
                    }
                }
                dep = uri;
            }
            else
            {
                for (int i = 0; i < this.depList.Items.Count; i++)
                {
                    RadioButton b = this.depList.Items[i] as RadioButton;
                    if ((bool)b.IsChecked)
                    {
                        subindex = i;
                        subName = b.Content as String;
                        ok = true;
                        break;
                    }
                        
                }
            }


            if (!ok)
            {
                MessageBox.Show("Your configuration is incomplete. Tile cannot be created.");
                return;
            }

            int index = 1;
            int count = index;
          
            if (mindex == -1)
            {
                while (IsolatedStorageSettings.ApplicationSettings.Contains("sid" + index))
                {
                    index++;
                }
            }
            else
            {
                index = mindex;
            }



            if (IsolatedStorageSettings.ApplicationSettings.Contains("count"))
            {
                count = (int)IsolatedStorageSettings.ApplicationSettings["count"];
            }

            if (name.Contains("("))
            {
                name = name.Substring(0, name.IndexOf("(")-1);
            }

            IsolatedStorageSettings.ApplicationSettings["sid" + index] = sid;
            IsolatedStorageSettings.ApplicationSettings["name" + index] = name;

            IsolatedStorageSettings.ApplicationSettings["subway" + index] = this.metroCheck.IsChecked;
            IsolatedStorageSettings.ApplicationSettings["useBack" + index] = this.useBackCheck.IsChecked;

            if (!this.metroPreserve)
            {
                IsolatedStorageSettings.ApplicationSettings["subindex" + index] = subindex;
                IsolatedStorageSettings.ApplicationSettings["subname" + index] = subName;
            }
            IsolatedStorageSettings.ApplicationSettings["dep" + index] = dep;

            if( mindex == -1 )
                IsolatedStorageSettings.ApplicationSettings["count"] = count + 1;

            IsolatedStorageSettings.ApplicationSettings.Save();

            NavigationService.Navigate(new Uri("/Update.xaml?reset=y&id=" + index, UriKind.Relative));
           
        }



        private int mindex = -1;
        private string dep = null;
        private bool metroPreserve = false;

        protected override void OnNavigatedTo(System.Windows.Navigation.NavigationEventArgs e)
        {

            base.OnNavigatedTo(e);

          

            string id = null;
            if (NavigationContext.QueryString.TryGetValue("id", out id))
            {
                mindex = System.Int32.Parse(id);
                this.searchBox.Text = IsolatedStorageSettings.ApplicationSettings["name" + mindex] as string;
                this.name = searchBox.Text;
                this.sid = IsolatedStorageSettings.ApplicationSettings["sid" + mindex] as string;

                this.metroCheck.IsChecked = IsolatedStorageSettings.ApplicationSettings["subway" + mindex] as bool?;
                this.useBackCheck.IsChecked = IsolatedStorageSettings.ApplicationSettings["useBack" + mindex] as bool?;

                this.createButton.Content = "Update tile";
                this.addTilePan.Title = "Update tile";
                
                this.dep = IsolatedStorageSettings.ApplicationSettings["dep" + mindex] as string;
                this.depList.Items.Clear();

                if (!(bool)this.metroCheck.IsChecked)
                {
                    String[] deps = dep.Split('&');
                   
                    foreach (String s in deps)
                    {
                        CheckBox v = new CheckBox();
                        string k = System.Uri.UnescapeDataString(s);
                        if (k.Length > 3)
                        {
                            k = k.Substring(3);
                            v.Content = k;
                            v.IsChecked = true;
                            this.depList.Items.Add(v);
                        }
                    }
                }
                else
                {
                    string n = IsolatedStorageSettings.ApplicationSettings["subname" + mindex] as string;
                    RadioButton b = new RadioButton();
                    b.Content = n;
                    b.IsChecked = true;
                    this.depList.Items.Add(b);
                    metroPreserve = true;
                }
                //IsolatedStorageSettings.ApplicationSettings["subindex" + index] = subindex;
                
            }
            else
            {
                mindex = -1;
                dep = null;
                
            }

        }

        private void searchBox_TextChanged(object sender, TextChangedEventArgs e)
        {

        }

        private void button1_Click(object sender, RoutedEventArgs e)
        {
            
            if (sid == null)
            {
                MessageBox.Show("You need to choose a stop first!");
            }
            else
            {
                this.metroPreserve = false;
                this.depList.Items.Clear();
                this.depList.Items.Add("Fetching...");
                DepartureList.FetchDep(sid, this.depList, (bool)this.metroCheck.IsChecked);
            }
        }

        private void metroCheck_Checked(object sender, RoutedEventArgs e)
        {
           
        }

        private void metroCheck_Click(object sender, RoutedEventArgs e)
        {
            this.sid = null;
            this.searchBox.Text = "";
            this.depList.Items.Clear();
        }

        private void searchBox_GotFocus(object sender, RoutedEventArgs e)
        {
            this.searchBox.Text = "";
        }

    }
}