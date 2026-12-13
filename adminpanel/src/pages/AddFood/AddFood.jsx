import React, { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { addFood, getFood, updateFood } from "../../services/foodService";
import { toast } from "react-toastify";
import "./AddFood.css";
import { menuCategories } from "../../constants/menuCategories";

const MAX_IMAGE_SIZE = 5 * 1024 * 1024;

const AddFood = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEditing = Boolean(id);
  const [image, setImage] = useState(null);
  const [existingImageUrl, setExistingImageUrl] = useState("");
  const [isLoading, setIsLoading] = useState(isEditing);
  const [isSaving, setIsSaving] = useState(false);
  const [data, setData] = useState({
    name: "",
    description: "",
    category: menuCategories[0],
    price: "",
    available: true,
  });

  const imagePreview = useMemo(
    () => (image ? URL.createObjectURL(image) : existingImageUrl),
    [image, existingImageUrl]
  );

  useEffect(() => {
    if (!image) return undefined;
    return () => URL.revokeObjectURL(imagePreview);
  }, [image, imagePreview]);

  useEffect(() => {
    if (!isEditing) return;

    let active = true;
    const loadFood = async () => {
      try {
        const food = await getFood(id);
        if (!active) return;
        setData({
          name: food.name,
          description: food.description,
          category: food.category,
          price: food.price,
          available: food.available !== false,
        });
        setExistingImageUrl(food.imageUrl || "");
      } catch {
        if (active) {
          toast.error("Could not load this food item");
          navigate("/list", { replace: true });
        }
      } finally {
        if (active) setIsLoading(false);
      }
    };

    void loadFood();
    return () => { active = false; };
  }, [id, isEditing, navigate]);

  const onChangeHandler = (event) => {
    const name = event.target.name;
    const value = event.target.value;
    setData((data) => ({ ...data, [name]: value }));
  };

  const onImageChange = (event) => {
    const selectedImage = event.target.files?.[0];

    if (!selectedImage) {
      setImage(null);
      return;
    }

    if (!selectedImage.type.startsWith("image/")) {
      toast.error("Please select an image file");
      event.target.value = "";
      setImage(null);
      return;
    }

    if (selectedImage.size > MAX_IMAGE_SIZE) {
      toast.error("Image must be smaller than 5 MB");
      event.target.value = "";
      setImage(null);
      return;
    }

    setImage(selectedImage);
  };

  const onSubmitHandler = async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    if (!image && !existingImageUrl) {
      toast.error("Please select an image");
      return;
    }

    setIsSaving(true);
    try {
      if (isEditing) {
        await updateFood(id, data, image);
        toast.success("Food updated successfully");
        navigate("/list");
      } else {
        await addFood(data, image);
        toast.success("Food added successfully");
        setData({
          name: "",
          description: "",
          category: menuCategories[0],
          price: "",
          available: true,
        });
        setImage(null);
        form.reset();
      }
    } catch (error) {
      if (error.response?.status === 413) {
        toast.error("Image is too large. Please choose an image under 5 MB");
      } else {
        toast.error(isEditing ? "Error updating food" : "Error adding food");
      }
    } finally {
      setIsSaving(false);
    }
  };
  if (isLoading) {
    return <div className="empty-state admin-panel"><div className="empty-state-icon"><i className="bi bi-arrow-repeat spin" aria-hidden="true" /></div><h3>Loading food details</h3><p>Getting the latest menu information.</p></div>;
  }

  return (
    <div>
      <div className="page-heading">
        <div>
          <p className="eyebrow">Menu management</p>
          <h1>{isEditing ? "Edit Food" : "Add Food"}</h1>
          <p>{isEditing ? "Update the dish details, price, or availability." : "Bring a new favourite to your menu."}</p>
        </div>
        <span className="page-heading-art" aria-hidden="true"><i className="bi bi-stars" /></span>
      </div>
      <form className="add-food-layout" onSubmit={onSubmitHandler}>
        <section className="admin-panel">
          <div className="panel-heading"><div><h2>Food details</h2><p>Keep it clear, appetising, and easy to find.</p></div><span className="panel-step">01</span></div>
          <div className="food-details-fields">
            <div className="field-group">
              <label htmlFor="name">Food name <span>*</span></label>
              <input type="text" placeholder="e.g. Chicken Biryani" id="name" required name="name" onChange={onChangeHandler} value={data.name} />
            </div>
            <div className="field-group">
              <label htmlFor="description">Description <span>*</span></label>
              <textarea placeholder="Tell customers what makes this dish special..." id="description" rows="5" required name="description" onChange={onChangeHandler} value={data.description} />
              <small>A short, delicious description works best.</small>
            </div>
            <div className="field-row">
              <div className="field-group">
                <label htmlFor="category">Category <span>*</span></label>
                <select name="category" id="category" onChange={onChangeHandler} value={data.category}>
                  {menuCategories.map((category) => <option key={category} value={category}>{category}</option>)}
                </select>
              </div>
              <div className="field-group">
                <label htmlFor="price">Price <span>*</span></label>
                <input type="number" name="price" placeholder="₹ 200" id="price" min="0" step="0.01" required onChange={onChangeHandler} value={data.price} />
              </div>
            </div>
            <div className="availability-field">
              <div><label htmlFor="available">Available to order</label><p>Customers can add this dish to their cart.</p></div>
              <label className="availability-switch">
                <input type="checkbox" id="available" name="available" checked={data.available} onChange={(event) => setData((current) => ({ ...current, available: event.target.checked }))} />
                <span aria-hidden="true" />
                <strong>{data.available ? "Available" : "Unavailable"}</strong>
              </label>
            </div>
          </div>
          <div className="form-actions"><p><i className="bi bi-shield-check me-1" aria-hidden="true" /> Your menu is in good hands.</p><div className="form-action-buttons">{isEditing && <Link to="/list" className="admin-button button-outline">Cancel</Link>}<button type="submit" className="admin-button button-red" disabled={isSaving}><i className={`bi ${isEditing ? "bi-check2" : "bi-plus-lg"}`} aria-hidden="true" /> {isSaving ? "Saving..." : isEditing ? "Save changes" : "Add to menu"}</button></div></div>
        </section>
        <div className="food-image-column">
          <section className="admin-panel">
            <div className="panel-heading"><div><h2>Food image</h2><p>Make it look as good as it tastes.</p></div><span className="panel-step">02</span></div>
            <label htmlFor="image" className={`upload-area ${imagePreview ? "has-image" : ""}`}>
              {imagePreview ? <img src={imagePreview} alt={image ? "Selected food preview" : `${data.name} current`} /> : <><i className="bi bi-cloud-arrow-up" aria-hidden="true" /><strong>Upload a food image</strong><span>PNG, JPG up to 5MB</span></>}
              {imagePreview && <span>Choose a different image</span>}
              <input type="file" id="image" accept="image/*" onChange={onImageChange} />
            </label>
            {isEditing && !image && existingImageUrl && <p className="upload-filename"><i className="bi bi-check2-circle me-1" aria-hidden="true" />The current image will be kept.</p>}
            {image && <p className="upload-filename"><i className="bi bi-paperclip me-1" aria-hidden="true" />{image.name}</p>}
          </section>
          <div className="menu-tip"><i className="bi bi-lightbulb" aria-hidden="true" /><h3>A good first impression</h3><p>Bright, well-lit photos help customers discover their next favourite dish.</p></div>
        </div>
      </form>
    </div>
  );
};

export default AddFood;
